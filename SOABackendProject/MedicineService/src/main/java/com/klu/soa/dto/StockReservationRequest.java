package com.klu.soa.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class StockReservationRequest {
    @NotNull
    @Min(1)
    private Integer quantity;

    @NotBlank
    private String reservationId;

    public StockReservationRequest() {
    }

    public StockReservationRequest(Integer quantity, String reservationId) {
        this.quantity = quantity;
        this.reservationId = reservationId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getReservationId() {
        return reservationId;
    }

    public void setReservationId(String reservationId) {
        this.reservationId = reservationId;
    }
}