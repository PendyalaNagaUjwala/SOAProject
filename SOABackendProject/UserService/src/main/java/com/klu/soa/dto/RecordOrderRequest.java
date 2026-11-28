package com.klu.soa.dto;

import java.time.LocalDate;

public record RecordOrderRequest(Long orderId, Long medicineId, Integer quantity,
                                 Double totalAmount, String status, LocalDate expiryDate) {
}