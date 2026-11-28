package com.klu.soa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClient;

import com.klu.soa.dto.CreateOrderRequest;
import com.klu.soa.entity.Order;
import com.klu.soa.repository.OrderRepository;

class OrderServiceFlowTest {
    private MockRestServiceServer medicineServer;
    private MockRestServiceServer paymentServer;
    private MockRestServiceServer deliveryServer;
    private MockRestServiceServer userServer;
    private OrderRepository orderRepository;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        RestClient.Builder medicineBuilder = RestClient.builder().baseUrl("http://medicine");
        RestClient.Builder paymentBuilder = RestClient.builder().baseUrl("http://payment");
        RestClient.Builder deliveryBuilder = RestClient.builder().baseUrl("http://delivery");
        RestClient.Builder userBuilder = RestClient.builder().baseUrl("http://user");
        medicineServer = MockRestServiceServer.bindTo(medicineBuilder).build();
        paymentServer = MockRestServiceServer.bindTo(paymentBuilder).build();
        deliveryServer = MockRestServiceServer.bindTo(deliveryBuilder).build();
        userServer = MockRestServiceServer.bindTo(userBuilder).build();

        orderRepository = org.mockito.Mockito.mock(OrderRepository.class);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            if (order.getId() == null) {
                order.setId(42L);
            }
            return order;
        });
        orderService = new OrderService(orderRepository, medicineBuilder.build(), userBuilder.build(),
                paymentBuilder.build(), deliveryBuilder.build(), "test-internal-token");
    }

    @Test
    void createsOrderAfterStockReservationPaymentAndDeliveryAssignment() {
        medicineServer.expect(requestTo("http://medicine/api/medicines/8/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Token", "test-internal-token"))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.reservationId").isNotEmpty())
                .andRespond(withSuccess("""
                        {"message":"reserved","data":{"medicineId":8,"unitPrice":12.50,
                        "remainingStock":4,"expiryDate":"2027-01-01"}}
                        """, MediaType.APPLICATION_JSON));
        paymentServer.expect(requestTo("http://payment/api/payments"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Token", "test-internal-token"))
                .andExpect(jsonPath("$.orderId").value(42))
                .andExpect(jsonPath("$.amount").value(25.0))
                .andRespond(withSuccess("""
                        {"id":101,"status":"CAPTURED"}
                        """, MediaType.APPLICATION_JSON));
        deliveryServer.expect(requestTo("http://delivery/api/deliveries"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Token", "test-internal-token"))
                .andExpect(jsonPath("$.orderId").value(42))
                .andRespond(withSuccess("""
                        {"id":202,"trackingNumber":"APX-TRACK42","status":"ASSIGNED"}
                        """, MediaType.APPLICATION_JSON));
        userServer.expect(requestTo("http://user/api/users/me/orders"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.orderId").value(42))
                .andRespond(withSuccess());

        CreateOrderRequest request = new CreateOrderRequest();
        request.setUserId(7L);
        request.setMedicineId(8L);
        request.setQuantity(2);

        Order order = orderService.createOrder(request, "Bearer test-token");

        assertEquals(Order.OrderStatus.CONFIRMED, order.getStatus());
        assertEquals(25.0, order.getTotalAmount());
        assertEquals(101L, order.getPaymentId());
        assertEquals("APX-TRACK42", order.getTrackingNumber());
        assertEquals(LocalDate.of(2027, 1, 1), order.getExpiryDate());
        medicineServer.verify();
        paymentServer.verify();
        deliveryServer.verify();
        userServer.verify();
    }

    @Test
    void releasesStockAndRefundsPaymentWhenDeliveryAssignmentFails() {
        medicineServer.expect(requestTo("http://medicine/api/medicines/8/reserve"))
                .andExpect(jsonPath("$.reservationId").isNotEmpty())
                .andRespond(withSuccess("""
                        {"message":"reserved","data":{"medicineId":8,"unitPrice":12.50,
                        "remainingStock":4,"expiryDate":"2027-01-01"}}
                        """, MediaType.APPLICATION_JSON));
        medicineServer.expect(requestTo("http://medicine/api/medicines/8/release"))
                .andExpect(header("X-Internal-Token", "test-internal-token"))
                .andExpect(jsonPath("$.reservationId").isNotEmpty())
                .andRespond(withSuccess());
        paymentServer.expect(requestTo("http://payment/api/payments"))
                .andRespond(withSuccess("""
                        {"id":101,"status":"CAPTURED"}
                        """, MediaType.APPLICATION_JSON));
        paymentServer.expect(requestTo("http://payment/api/payments/42/refund"))
                .andExpect(header("X-Internal-Token", "test-internal-token"))
                .andRespond(withSuccess());
        deliveryServer.expect(requestTo("http://delivery/api/deliveries"))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators
                        .withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        deliveryServer.expect(requestTo("http://delivery/api/deliveries/42/cancel"))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators
                        .withStatus(HttpStatus.NOT_FOUND));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setUserId(7L);
        request.setMedicineId(8L);
        request.setQuantity(2);

        assertThrows(RestClientResponseException.class,
                () -> orderService.createOrder(request, "Bearer test-token"));

        medicineServer.verify();
        paymentServer.verify();
        deliveryServer.verify();
        verify(orderRepository).delete(any(Order.class));
    }
}
