package com.klu.soa.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Digits;

public record PaymentRequest(
		@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
		@NotBlank @Pattern(regexp = "[A-Z]{3}", message = "Currency must be a 3-letter uppercase code") String currency,
		@NotNull @Positive Long orderId,
		@NotBlank @jakarta.validation.constraints.Email String manufacturerEmail) {
}
