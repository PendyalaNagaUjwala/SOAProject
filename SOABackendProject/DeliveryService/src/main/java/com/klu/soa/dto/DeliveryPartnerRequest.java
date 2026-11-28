package com.klu.soa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeliveryPartnerRequest(
		@NotBlank @Size(max = 100) String fullName,
		@NotBlank @Size(min = 10, max = 15) String phone,
		@NotBlank @Size(max = 50) String vehicleType) {
}
