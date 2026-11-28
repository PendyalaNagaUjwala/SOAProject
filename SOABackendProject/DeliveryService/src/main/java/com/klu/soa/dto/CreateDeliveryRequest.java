package com.klu.soa.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateDeliveryRequest(
		@NotNull @Positive Long orderId,
		@NotBlank @Email String customerEmail,
		@NotBlank @Size(max = 500) String deliveryAddress,
		@NotBlank @Email String deliveryPartnerEmail) {
}
