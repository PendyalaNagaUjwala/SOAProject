package com.klu.soa.dto;

import jakarta.validation.constraints.NotNull;

public record AssignDeliveryRequest(@NotNull Long orderId) {
}
