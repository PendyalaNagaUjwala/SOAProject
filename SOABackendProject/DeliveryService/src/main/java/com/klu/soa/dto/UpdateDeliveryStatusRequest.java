package com.klu.soa.dto;

import com.klu.soa.entity.Delivery.DeliveryStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateDeliveryStatusRequest(@NotNull DeliveryStatus status) {
}
