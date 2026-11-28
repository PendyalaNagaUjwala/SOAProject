package com.klu.soa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import com.klu.soa.dto.CreateOrderRequest;
import com.klu.soa.entity.Order;
import com.klu.soa.repository.OrderRepository;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.http.HttpMethod;
import org.mockito.Mockito;

class OrderServiceWorkflowTests {
	@Test
	void orderUsesAuthenticatedProfileAndReservesStockExactlyOncePerRequestKey() {
		var userClientBuilder = RestClient.builder().baseUrl("http://users");
		var medicineClientBuilder = RestClient.builder().baseUrl("http://medicines");
		MockRestServiceServer userServer = MockRestServiceServer.bindTo(userClientBuilder).build();
		MockRestServiceServer medicineServer = MockRestServiceServer.bindTo(medicineClientBuilder).build();

		userServer.expect(requestTo("http://users/api/users/me"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header("Authorization", "Bearer customer-token"))
				.andRespond(withSuccess("""
						{"id":7,"fullName":"Customer","email":"customer@example.com","phone":"1234567890","role":"CUSTOMER"}
						""", MediaType.APPLICATION_JSON));
		medicineServer.expect(requestTo("http://medicines/api/medicines/4/reserve"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Bearer customer-token"))
				.andExpect(content().json("{\"orderId\":21,\"quantity\":2}"))
				.andRespond(withSuccess("""
						{"message":"reserved","data":{"medicineId":4,"unitPrice":12.5,"remainingStock":8,"expiryDate":"2027-12-31"}}
						""", MediaType.APPLICATION_JSON));

		OrderRepository repository = Mockito.mock(OrderRepository.class);
		when(repository.findByCustomerEmailAndClientRequestKey("customer@example.com", "request-1"))
				.thenReturn(Optional.empty());
		when(repository.saveAndFlush(any(Order.class))).thenAnswer(invocation -> {
			Order order = invocation.getArgument(0);
			order.setId(21L);
			return order;
		});
		when(repository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		OrderService service = new OrderService(repository, medicineClientBuilder.build(), userClientBuilder.build());
		CreateOrderRequest request = new CreateOrderRequest();
		request.setMedicineId(4L);
		request.setQuantity(2);

		Order order = service.createOrder(request, "Bearer customer-token", "request-1");

		assertEquals(7L, order.getUserId());
		assertEquals("customer@example.com", order.getCustomerEmail());
		assertEquals(25.0, order.getTotalAmount());
		assertEquals(Order.OrderStatus.CONFIRMED, order.getStatus());
		assertEquals(LocalDate.of(2027, 12, 31), order.getExpiryDate());
		userServer.verify();
		medicineServer.verify();
	}

	@Test
	void customersCanOnlyFetchTheirOwnOrders() {
		OrderRepository repository = Mockito.mock(OrderRepository.class);
		when(repository.findByIdAndCustomerEmail(8L, "other@example.com")).thenReturn(Optional.empty());
		OrderService service = new OrderService(repository, RestClient.builder().build(),
				RestClient.builder().build());

		assertTrue(service.getOrderById(8L, "other@example.com", false).isEmpty());
	}

	@Test
	void retryWithSameKeyReturnsExistingOrderWithoutReservingAgain() {
		var userClientBuilder = RestClient.builder().baseUrl("http://users");
		var medicineClientBuilder = RestClient.builder().baseUrl("http://medicines");
		MockRestServiceServer userServer = MockRestServiceServer.bindTo(userClientBuilder).build();
		MockRestServiceServer medicineServer = MockRestServiceServer.bindTo(medicineClientBuilder).build();
		userServer.expect(requestTo("http://users/api/users/me"))
				.andRespond(withSuccess("""
						{"id":7,"fullName":"Customer","email":"customer@example.com","phone":"1234567890","role":"CUSTOMER"}
						""", MediaType.APPLICATION_JSON));

		Order existing = new Order();
		existing.setId(21L);
		existing.setCustomerEmail("customer@example.com");
		existing.setMedicineId(4L);
		existing.setQuantity(2);
		existing.setStatus(Order.OrderStatus.CONFIRMED);
		OrderRepository repository = Mockito.mock(OrderRepository.class);
		when(repository.findByCustomerEmailAndClientRequestKey("customer@example.com", "request-1"))
				.thenReturn(Optional.of(existing));

		OrderService service = new OrderService(repository, medicineClientBuilder.build(), userClientBuilder.build());
		CreateOrderRequest request = new CreateOrderRequest();
		request.setMedicineId(4L);
		request.setQuantity(2);

		assertEquals(existing, service.createOrder(request, "Bearer customer-token", "request-1"));
		userServer.verify();
		medicineServer.verify();
	}
}
