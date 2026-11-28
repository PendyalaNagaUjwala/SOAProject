package com.klu.soa.entity;

import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "stock_reservations")
public class StockReservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private Long orderId;

    @Column(nullable = false, updatable = false)
    private Long medicineId;

    @Column(nullable = false, updatable = false)
    private Integer quantity;

    @Column(nullable = false, updatable = false)
    private Double unitPrice;

    private LocalDate expiryDate;

    @Column(nullable = false, updatable = false)
    private Integer remainingStock;

    @Column(nullable = false)
    private boolean released;

    protected StockReservation() {
    }

    public StockReservation(Long orderId, Long medicineId, Integer quantity, Double unitPrice,
                            LocalDate expiryDate, Integer remainingStock) {
        this.orderId = orderId;
        this.medicineId = medicineId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.expiryDate = expiryDate;
        this.remainingStock = remainingStock;
    }

    public Long getOrderId() { return orderId; }
    public Long getMedicineId() { return medicineId; }
    public Integer getQuantity() { return quantity; }
    public Double getUnitPrice() { return unitPrice; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public Integer getRemainingStock() { return remainingStock; }
    public boolean isReleased() { return released; }
    public void setReleased(boolean released) { this.released = released; }
}
