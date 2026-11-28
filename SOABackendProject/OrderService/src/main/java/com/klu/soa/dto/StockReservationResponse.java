package com.klu.soa.dto;

import java.time.LocalDate;

public record StockReservationResponse(Long medicineId, Double unitPrice, Integer remainingStock,
									   LocalDate expiryDate) {
}