package com.klu.soa.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.klu.soa.dto.CreateOrderRequest;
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

    public OrderService(OrderRepository orderRepository, RestClient medicineRestClient,
                        RestClient userRestClient) {
        this.orderRepository = orderRepository;
        this.medicineRestClient = medicineRestClient;
        this.userRestClient = userRestClient;
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public Optional<Order> getOrderById(Long id) {
        return orderRepository.findById(id);
    }

    public Order createOrder(CreateOrderRequest request, String authorizationHeader) {
        StockReservationResponse medicine = medicineRestClient.post()
                .uri("/api/medicines/{id}/reserve", request.getMedicineId())
                .header("Authorization", authorizationHeader)
                .body(new StockReservationRequest(request.getQuantity()))
                .retrieve()
                .body(StockReservationResponse.class);
        Order order = new Order();
        order.setUserId(request.getUserId());
        order.setMedicineId(request.getMedicineId());
        order.setQuantity(request.getQuantity());
        order.setTotalAmount(medicine.unitPrice() * order.getQuantity());
        order.setExpiryDate(medicine.expiryDate());
        order.setStatus(Order.OrderStatus.CONFIRMED);
        Order savedOrder = orderRepository.save(order);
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
}
