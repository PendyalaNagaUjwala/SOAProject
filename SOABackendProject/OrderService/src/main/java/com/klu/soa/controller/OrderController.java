package com.klu.soa.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;

import com.klu.soa.dto.CreateOrderRequest;
import com.klu.soa.dto.ApiResponse;
import com.klu.soa.entity.Order;
import com.klu.soa.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public List<Order> getAllOrders() {
        return orderService.getAllOrders();
    }

    @GetMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<Order> getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Order>> createOrder(@Valid @RequestBody CreateOrderRequest request,
                                             @Parameter(description = "Customer JWT token: Bearer <customer-token>")
                                             @RequestHeader("Authorization") String authorizationHeader) {
        return new ResponseEntity<>(new ApiResponse<>("Order added successfully",
                orderService.createOrder(request, authorizationHeader)), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<Order>> updateOrder(@PathVariable Long id, @Valid @RequestBody Order order) {
        return orderService.updateOrder(id, order)
                .map(updatedOrder -> ResponseEntity.ok(new ApiResponse<>(
                        "Order updated successfully", updatedOrder)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/status")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<Order>> updateStatus(@PathVariable Long id,
                                              @RequestParam Order.OrderStatus status,
                                              @RequestHeader("Authorization") String authorizationHeader) {
        return orderService.updateStatus(id, status, authorizationHeader)
                .map(updatedOrder -> ResponseEntity.ok(new ApiResponse<>(
                        "Order status updated successfully", updatedOrder)))
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<Void>> deleteOrder(@PathVariable Long id) {
        if (orderService.deleteOrder(id)) {
            return ResponseEntity.ok(new ApiResponse<>("Order deleted successfully", null));
        }
        return ResponseEntity.notFound().build();
    }
}
