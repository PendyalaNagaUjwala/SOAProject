package com.klu.soa.controller;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.klu.soa.dto.AssignDeliveryRequest;
import com.klu.soa.entity.Delivery;
import com.klu.soa.service.DeliveryService;
import com.klu.soa.security.InternalServiceAuth;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {
    private final DeliveryService deliveryService;
    private final InternalServiceAuth internalServiceAuth;

    public DeliveryController(DeliveryService deliveryService, InternalServiceAuth internalServiceAuth) {
        this.deliveryService = deliveryService;
        this.internalServiceAuth = internalServiceAuth;
    }

    @PostMapping
    public ResponseEntity<Delivery> assign(@Valid @RequestBody AssignDeliveryRequest request,
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken) {
        internalServiceAuth.requireValid(internalToken);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(deliveryService.assign(request, currentSubject()));
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<Delivery> getByOrder(@PathVariable Long orderId) {
        Optional<Delivery> delivery = deliveryService.findByOrderId(orderId,
                currentSubject(), isAdministrator());
        return delivery.map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{orderId}/cancel")
    public Delivery cancel(@PathVariable Long orderId,
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken) {
        internalServiceAuth.requireValid(internalToken);
        return deliveryService.cancel(orderId, currentSubject(), isAdministrator());
    }

    @PatchMapping("/{id}/status")
    public Delivery updateStatus(@PathVariable Long id,
                                 @RequestParam Delivery.DeliveryStatus status) {
        return deliveryService.updateStatus(id, status);
    }

    private String currentSubject() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private boolean isAdministrator() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
