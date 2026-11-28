package com.klu.soa.entity;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "deliveries")
public class Delivery {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, updatable = false)
	private Long orderId;

	@Column(nullable = false, updatable = false)
	private String manufacturerEmail;

	@Column(nullable = false, updatable = false)
	private String customerEmail;

	@Column(nullable = false, updatable = false, length = 500)
	private String deliveryAddress;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "delivery_partner_id", nullable = false, updatable = false)
	private DeliveryPartner deliveryPartner;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private DeliveryStatus status = DeliveryStatus.ASSIGNED;

	@Column(nullable = false, updatable = false)
	private Instant assignedAt = Instant.now();

	private Instant deliveredAt;

	public Long getId() { return id; }
	public Long getOrderId() { return orderId; }
	public void setOrderId(Long orderId) { this.orderId = orderId; }
	public String getManufacturerEmail() { return manufacturerEmail; }
	public void setManufacturerEmail(String manufacturerEmail) { this.manufacturerEmail = manufacturerEmail; }
	public String getCustomerEmail() { return customerEmail; }
	public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
	public String getDeliveryAddress() { return deliveryAddress; }
	public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
	public DeliveryPartner getDeliveryPartner() { return deliveryPartner; }
	public void setDeliveryPartner(DeliveryPartner deliveryPartner) { this.deliveryPartner = deliveryPartner; }
	public DeliveryStatus getStatus() { return status; }
	public void setStatus(DeliveryStatus status) { this.status = status; }
	public Instant getAssignedAt() { return assignedAt; }
	public Instant getDeliveredAt() { return deliveredAt; }
	public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; }

	public enum DeliveryStatus {
		ASSIGNED,
		PICKED_UP,
		OUT_FOR_DELIVERY,
		DELIVERED,
		CANCELLED
	}
}
