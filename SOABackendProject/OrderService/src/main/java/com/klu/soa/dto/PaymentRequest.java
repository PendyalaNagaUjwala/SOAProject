package com.klu.soa.dto;

import java.math.BigDecimal;

import com.klu.soa.entity.PaymentMethod;

public record PaymentRequest(Long orderId, BigDecimal amount, PaymentMethod method) {
}
