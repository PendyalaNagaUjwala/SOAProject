package com.klu.soa.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.klu.soa.dto.PaymentRequest;
import com.klu.soa.entity.Payment;
import com.klu.soa.repository.PaymentRepository;

@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment charge(PaymentRequest request, String customerSubject) {
        Optional<Payment> existing = paymentRepository.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            Payment payment = existing.get();
            if (!payment.getCustomerSubject().equals(customerSubject)
                    || payment.getAmount().compareTo(request.amount()) != 0
                    || payment.getMethod() != request.method()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A different payment already exists for this order");
            }
            return payment;
        }

        Payment payment = new Payment();
        payment.setOrderId(request.orderId());
        payment.setCustomerSubject(customerSubject);
        payment.setAmount(request.amount());
        payment.setMethod(request.method());
        payment.setStatus(Payment.PaymentStatus.CAPTURED);
        payment.setGatewayReference("DEMO-" + UUID.randomUUID());
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment refund(Long orderId, String customerSubject, boolean administrator) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Payment not found for order " + orderId));
        if (!administrator && !payment.getCustomerSubject().equals(customerSubject)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Payment does not belong to the authenticated customer");
        }
        if (payment.getStatus() == Payment.PaymentStatus.CAPTURED) {
            payment.setStatus(Payment.PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
        }
        return payment;
    }

    public Optional<Payment> findByOrderId(Long orderId, String customerSubject, boolean administrator) {
        Optional<Payment> payment = paymentRepository.findByOrderId(orderId);
        payment.ifPresent(value -> {
            if (!administrator && !value.getCustomerSubject().equals(customerSubject)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Payment does not belong to the authenticated customer");
            }
        });
        return payment;
    }
}
