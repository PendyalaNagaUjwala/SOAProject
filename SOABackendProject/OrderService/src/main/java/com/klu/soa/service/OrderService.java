package com.klu.soa.service;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.klu.soa.dto.CreateOrderRequest;
import com.klu.soa.dto.StockReservationRequest;
import com.klu.soa.dto.StockReservationResponse;
import com.klu.soa.dto.ApiResponse;
import com.klu.soa.dto.StockReleaseRequest;
import com.klu.soa.dto.UserProfileResponse;
import com.klu.soa.entity.Order;
import com.klu.soa.repository.OrderRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final RestClient medicineRestClient;
    private final RestClient userRestClient;

    public OrderService(OrderRepository orderRepository, RestClient medicineRestClient,
                        RestClient userRestClient) {
        this.orderRepository = orderRepository;
        this.medicineRestClient = medicineRestClient;
        this.userRestClient = userRestClient;
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public Optional<Order> getOrderById(Long id, String customerEmail, boolean isAdmin) {
        return isAdmin ? orderRepository.findById(id)
                : orderRepository.findByIdAndCustomerEmail(id, customerEmail);
    }

    public List<Order> getMyOrders(String customerEmail) {
        return orderRepository.findByCustomerEmailOrderByOrderDateDesc(customerEmail);
    }

    public Order createOrder(CreateOrderRequest request, String authorizationHeader, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key is required");
        }
        String requestKey = idempotencyKey.trim();
        if (requestKey.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must be at most 100 characters");
        }
        UserProfileResponse user = userRestClient.get()
                .uri("/api/users/me")
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(UserProfileResponse.class);
        if (user == null || user.id() == null || user.email() == null || user.email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "User service returned an incomplete profile");
        }
        Optional<Order> previousOrder =
                orderRepository.findByCustomerEmailAndClientRequestKey(user.email(), requestKey);
        if (previousOrder.isPresent()) {
            Order existing = previousOrder.get();
            if (!existing.getMedicineId().equals(request.getMedicineId())
                    || !existing.getQuantity().equals(request.getQuantity())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Idempotency-Key was already used for a different order");
            }
            if (existing.getStatus() == Order.OrderStatus.FAILED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The original order failed");
            }
            if (existing.getStatus() != Order.OrderStatus.PROCESSING) {
                return existing;
            }
            return completeOrder(existing, authorizationHeader);
        }

        Order order = new Order();
        order.setUserId(user.id());
        order.setCustomerEmail(user.email());
        order.setClientRequestKey(requestKey);
        order.setMedicineId(request.getMedicineId());
        order.setQuantity(request.getQuantity());
        order.setStatus(Order.OrderStatus.PROCESSING);
        Order savedOrder;
        try {
            savedOrder = orderRepository.saveAndFlush(order);
        } catch (DataIntegrityViolationException exception) {
            Order concurrentOrder = orderRepository
                    .findByCustomerEmailAndClientRequestKey(user.email(), requestKey)
                    .orElseThrow(() -> exception);
            return completeOrder(concurrentOrder, authorizationHeader);
        }
        return completeOrder(savedOrder, authorizationHeader);
    }

    private Order completeOrder(Order savedOrder, String authorizationHeader) {
        StockReservationResponse medicine;
        try {
            ApiResponse<StockReservationResponse> response = medicineRestClient.post()
                    .uri("/api/medicines/{id}/reserve", savedOrder.getMedicineId())
                    .header("Authorization", authorizationHeader)
                    .body(new StockReservationRequest(savedOrder.getId(), savedOrder.getQuantity()))
                    .retrieve()
                    .body(new ParameterizedTypeReference<ApiResponse<StockReservationResponse>>() {});
            if (response == null || response.data() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Medicine service returned no stock reservation details");
            }
            medicine = response.data();
        } catch (HttpClientErrorException exception) {
            savedOrder.setStatus(Order.OrderStatus.FAILED);
            orderRepository.save(savedOrder);
            throw exception;
        }
        savedOrder.setTotalAmount(medicine.unitPrice() * savedOrder.getQuantity());
        savedOrder.setExpiryDate(medicine.expiryDate());
        savedOrder.setStatus(Order.OrderStatus.CONFIRMED);
        savedOrder = orderRepository.save(savedOrder);
        return savedOrder;
    }

    public Optional<Order> updateStatus(Long id, Order.OrderStatus status, String authorizationHeader) {
        return orderRepository.findById(id).map(existing -> {
            boolean allowed = switch (existing.getStatus()) {
                case CONFIRMED -> status == Order.OrderStatus.SHIPPED
                        || status == Order.OrderStatus.CANCELLED;
                case SHIPPED -> status == Order.OrderStatus.DELIVERED;
                default -> false;
            };
            if (!allowed) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Invalid order status transition from " + existing.getStatus() + " to " + status);
            }
            if (status == Order.OrderStatus.CANCELLED) {
                medicineRestClient.post()
                        .uri("/api/medicines/{id}/release", existing.getMedicineId())
                        .header("Authorization", authorizationHeader)
                        .body(new StockReleaseRequest(existing.getId()))
                        .retrieve()
                        .toBodilessEntity();
            }
            existing.setStatus(status);
            return orderRepository.save(existing);
        });
    }
}
