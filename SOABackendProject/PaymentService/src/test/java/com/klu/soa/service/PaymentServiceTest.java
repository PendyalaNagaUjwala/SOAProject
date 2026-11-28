package com.klu.soa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.klu.soa.dto.PaymentRequest;
import com.klu.soa.entity.Payment;
import com.klu.soa.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void chargesPaymentAndReturnsExistingPaymentForSameOrder() {
        PaymentRequest request = new PaymentRequest(12L, new BigDecimal("19.99"),
                Payment.PaymentMethod.CARD);
        when(paymentRepository.findByOrderId(12L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Payment payment = paymentService.charge(request, "customer@example.com");

        assertEquals(12L, payment.getOrderId());
        assertEquals(new BigDecimal("19.99"), payment.getAmount());
        assertEquals(Payment.PaymentStatus.CAPTURED, payment.getStatus());
        assertEquals("customer@example.com", payment.getCustomerSubject());
        when(paymentRepository.findByOrderId(12L)).thenReturn(Optional.of(payment));

        assertEquals(payment, paymentService.charge(request, "customer@example.com"));
        verify(paymentRepository).save(payment);
    }

    @Test
    void preventsCustomerFromRefundingAnotherCustomersPayment() {
        Payment payment = new Payment();
        payment.setOrderId(12L);
        payment.setCustomerSubject("owner@example.com");
        payment.setStatus(Payment.PaymentStatus.CAPTURED);
        when(paymentRepository.findByOrderId(12L)).thenReturn(Optional.of(payment));

        assertThrows(ResponseStatusException.class,
                () -> paymentService.refund(12L, "other@example.com", false));
        verify(paymentRepository, never()).save(any(Payment.class));
    }
}
