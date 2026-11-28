package com.klu.soa.dto;

import java.math.BigDecimal;

import com.klu.soa.entity.Payment.PaymentMethod;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Digits;

public record PaymentRequest(
        @NotNull Long orderId,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotNull PaymentMethod method) {
}
