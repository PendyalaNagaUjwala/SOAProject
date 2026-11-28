package com.klu.soa.service;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.klu.soa.dto.ApiResponse;
import com.klu.soa.dto.CreateOrderRequest;
import com.klu.soa.dto.DeliveryRequest;
import com.klu.soa.dto.DeliveryResult;
import com.klu.soa.dto.PaymentRequest;
import com.klu.soa.dto.PaymentResult;
import com.klu.soa.dto.StockReservationRequest;
import com.klu.soa.dto.StockReservationResponse;
import com.klu.soa.dto.UserOrderRecordRequest;
import com.klu.soa.dto.UserOrderStatusRequest;
import com.klu.soa.entity.Order;
import com.klu.soa.repository.OrderRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final RestClient medicineRestClient;
    private final RestClient userRestClient;
    private final RestClient paymentRestClient;
    private final RestClient deliveryRestClient;
    private final String internalServiceToken;

    public OrderService(OrderRepository orderRepository, RestClient medicineRestClient,
                        RestClient userRestClient, RestClient paymentRestClient,
                        RestClient deliveryRestClient,
                        @Value("${app.internal.token}") String internalServiceToken) {
        this.orderRepository = orderRepository;
        this.medicineRestClient = medicineRestClient;
        this.userRestClient = userRestClient;
        this.paymentRestClient = paymentRestClient;
        this.deliveryRestClient = deliveryRestClient;
        this.internalServiceToken = internalServiceToken;
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public Optional<Order> getOrderById(Long id) {
        return orderRepository.findById(id);
    }

    public Order createOrder(CreateOrderRequest request, String authorizationHeader) {
        String reservationId = UUID.randomUUID().toString();
        Order order = new Order();
        order.setUserId(request.getUserId());
        order.setMedicineId(request.getMedicineId());
        order.setQuantity(request.getQuantity());
        order.setStockReservationId(reservationId);

        PaymentResult payment = null;
        DeliveryResult delivery = null;
        boolean reservationAttempted = false;
        boolean paymentAttempted = false;
        boolean deliveryAttempted = false;
        BigDecimal totalAmount;
        try {
            reservationAttempted = true;
            ApiResponse<StockReservationResponse> reservation = medicineRestClient.post()
                    .uri("/api/medicines/{id}/reserve", request.getMedicineId())
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .body(new StockReservationRequest(request.getQuantity(), reservationId))
                    .retrieve()
                    .body(new ParameterizedTypeReference<ApiResponse<StockReservationResponse>>() {});
            if (reservation == null || reservation.data() == null
                    || reservation.data().unitPrice() == null || reservation.data().unitPrice() <= 0
                    || reservation.data().expiryDate() == null) {
                throw new IllegalStateException("Medicine service returned an invalid stock reservation");
            }
            StockReservationResponse medicine = reservation.data();
            totalAmount = BigDecimal.valueOf(medicine.unitPrice())
                    .multiply(BigDecimal.valueOf(order.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            order.setTotalAmount(totalAmount.doubleValue());
            order.setExpiryDate(medicine.expiryDate());
            order.setStatus(Order.OrderStatus.PENDING);
            order = orderRepository.save(order);

            paymentAttempted = true;
            payment = paymentRestClient.post()
                    .uri("/api/payments")
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .body(new PaymentRequest(order.getId(), totalAmount, request.getPaymentMethod()))
                    .retrieve()
                    .body(PaymentResult.class);
            if (payment == null || payment.id() == null || !"CAPTURED".equals(payment.status())) {
                throw new IllegalStateException("Payment service did not confirm payment capture");
            }

            deliveryAttempted = true;
            delivery = deliveryRestClient.post()
                    .uri("/api/deliveries")
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .body(new DeliveryRequest(order.getId()))
                    .retrieve()
                    .body(DeliveryResult.class);
            if (delivery == null || delivery.trackingNumber() == null) {
                throw new IllegalStateException("Delivery service did not assign a tracking number");
            }

            order.setPaymentId(payment.id());
            order.setTrackingNumber(delivery.trackingNumber());
            order.setStatus(Order.OrderStatus.CONFIRMED);
            order = orderRepository.save(order);
        } catch (RuntimeException failure) {
            compensate(order, request.getMedicineId(), request.getQuantity(), reservationId,
                    authorizationHeader, reservationAttempted, paymentAttempted, deliveryAttempted, failure);
            throw failure;
        }

        Order savedOrder = order;
        userRestClient.post()
            .uri("/api/users/me/orders")
            .header("Authorization", authorizationHeader)
            .body(new UserOrderRecordRequest(savedOrder.getId(), savedOrder.getMedicineId(),
                savedOrder.getQuantity(), savedOrder.getTotalAmount(), savedOrder.getStatus().name(),
                savedOrder.getExpiryDate()))
            .retrieve()
            .toBodilessEntity();
        return savedOrder;
    }

    private void compensate(Order order, Long medicineId, Integer quantity, String reservationId,
                            String authorizationHeader, boolean reservationAttempted,
                            boolean paymentAttempted, boolean deliveryAttempted, RuntimeException failure) {
        if (deliveryAttempted && order.getId() != null) {
            compensateCall(() -> deliveryRestClient.post()
                    .uri("/api/deliveries/{orderId}/cancel", order.getId())
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .retrieve()
                    .toBodilessEntity(), failure);
        }
        if (paymentAttempted && order.getId() != null) {
            compensateCall(() -> paymentRestClient.post()
                    .uri("/api/payments/{orderId}/refund", order.getId())
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .retrieve()
                    .toBodilessEntity(), failure);
        }
        if (reservationAttempted) {
            compensateCall(() -> medicineRestClient.post()
                    .uri("/api/medicines/{id}/release", medicineId)
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .body(new StockReservationRequest(quantity, reservationId))
                    .retrieve()
                    .toBodilessEntity(), failure);
        }
        if (order.getId() != null) {
            try {
                orderRepository.delete(order);
            } catch (RuntimeException compensationFailure) {
                failure.addSuppressed(compensationFailure);
            }
        }
    }

    private void compensateCall(Runnable compensation, RuntimeException failure) {
        try {
            compensation.run();
        } catch (RuntimeException compensationFailure) {
            failure.addSuppressed(compensationFailure);
        }
    }

    public Optional<Order> updateOrder(Long id, Order orderDetails) {
        return orderRepository.findById(id).map(existing -> {
            existing.setUserId(orderDetails.getUserId());
            existing.setMedicineId(orderDetails.getMedicineId());
            existing.setQuantity(orderDetails.getQuantity());
            existing.setTotalAmount(orderDetails.getTotalAmount());
            existing.setStatus(orderDetails.getStatus());
            return orderRepository.save(existing);
        });
    }

    public boolean deleteOrder(Long id) {
        if (!orderRepository.existsById(id)) {
            return false;
        }
        orderRepository.deleteById(id);
        return true;
    }

    public Optional<Order> updateStatus(Long id, Order.OrderStatus status, String authorizationHeader) {
        return orderRepository.findById(id).map(existing -> {
            if (existing.getStatus() == Order.OrderStatus.CANCELLED
                    && status != Order.OrderStatus.CANCELLED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A cancelled order cannot be reopened");
            }
            if (status == Order.OrderStatus.CANCELLED
                    && existing.getStatus() != Order.OrderStatus.CANCELLED) {
                if (existing.getStatus() == Order.OrderStatus.SHIPPED
                        || existing.getStatus() == Order.OrderStatus.DELIVERED) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "A shipped or delivered order cannot be cancelled");
                }
                cancelOrderWorkflows(existing, authorizationHeader);
            }
            existing.setStatus(status);
            Order savedOrder = orderRepository.save(existing);
            userRestClient.patch()
                    .uri("/api/users/order-history/{orderId}/status", id)
                    .header("Authorization", authorizationHeader)
                    .body(new UserOrderStatusRequest(status.name()))
                    .retrieve()
                    .toBodilessEntity();
            return savedOrder;
        });
    }

    private void cancelOrderWorkflows(Order order, String authorizationHeader) {
        if (order.getTrackingNumber() != null) {
            deliveryRestClient.post()
                    .uri("/api/deliveries/{orderId}/cancel", order.getId())
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .retrieve()
                    .toBodilessEntity();
        }
        if (order.getPaymentId() != null) {
            paymentRestClient.post()
                    .uri("/api/payments/{orderId}/refund", order.getId())
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .retrieve()
                    .toBodilessEntity();
        }
        if (order.getStockReservationId() != null) {
            medicineRestClient.post()
                    .uri("/api/medicines/{id}/release", order.getMedicineId())
                    .header("Authorization", authorizationHeader)
                    .header("X-Internal-Token", internalServiceToken)
                    .body(new StockReservationRequest(order.getQuantity(), order.getStockReservationId()))
                    .retrieve()
                    .toBodilessEntity();
        }
    }
}
