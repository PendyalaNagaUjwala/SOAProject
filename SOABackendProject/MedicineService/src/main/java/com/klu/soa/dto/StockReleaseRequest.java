package com.klu.soa.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockReleaseRequest(@NotNull @Positive Long orderId) {
}
