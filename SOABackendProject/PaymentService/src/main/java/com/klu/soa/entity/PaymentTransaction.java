package com.klu.soa.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "payment_transactions")
public class PaymentTransaction {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, updatable = false)
	private UUID transactionReference = UUID.randomUUID();

	@Column(nullable = false, unique = true, updatable = false)
	private Long orderId;

	@Column(nullable = false, updatable = false)
	private String customerEmail;

	@Column(nullable = false, updatable = false)
	private String manufacturerEmail;

	@Column(nullable = false, precision = 19, scale = 2, updatable = false)
	private BigDecimal amount;

	@Column(nullable = false, length = 3, updatable = false)
	private String currency;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private PaymentStatus status = PaymentStatus.SIMULATED_SUCCESS;

	@Column(nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	public Long getId() { return id; }
	public UUID getTransactionReference() { return transactionReference; }
	public Long getOrderId() { return orderId; }
	public void setOrderId(Long orderId) { this.orderId = orderId; }
	public String getCustomerEmail() { return customerEmail; }
	public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
	public String getManufacturerEmail() { return manufacturerEmail; }
	public void setManufacturerEmail(String manufacturerEmail) { this.manufacturerEmail = manufacturerEmail; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public PaymentStatus getStatus() { return status; }
	public Instant getCreatedAt() { return createdAt; }

	public enum PaymentStatus {
		SIMULATED_SUCCESS
	}
}
