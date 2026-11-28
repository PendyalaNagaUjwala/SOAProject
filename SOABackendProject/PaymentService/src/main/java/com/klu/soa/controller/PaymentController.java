package com.klu.soa.controller;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klu.soa.dto.PaymentRequest;
import com.klu.soa.entity.Payment;
import com.klu.soa.service.PaymentService;
import com.klu.soa.security.InternalServiceAuth;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;
    private final InternalServiceAuth internalServiceAuth;

    public PaymentController(PaymentService paymentService, InternalServiceAuth internalServiceAuth) {
        this.paymentService = paymentService;
        this.internalServiceAuth = internalServiceAuth;
    }

    @PostMapping
    public ResponseEntity<Payment> charge(@Valid @RequestBody PaymentRequest request,
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken) {
        internalServiceAuth.requireValid(internalToken);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.charge(request, currentSubject()));
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<Payment> getByOrder(@PathVariable Long orderId) {
        Optional<Payment> payment = paymentService.findByOrderId(orderId,
                currentSubject(), isAdministrator());
        return payment.map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{orderId}/refund")
    public Payment refund(@PathVariable Long orderId,
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken) {
        internalServiceAuth.requireValid(internalToken);
        return paymentService.refund(orderId, currentSubject(), isAdministrator());
    }

    private String currentSubject() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getName();
    }

    private boolean isAdministrator() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
