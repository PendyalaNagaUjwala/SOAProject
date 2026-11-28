package com.klu.soa.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.klu.soa.dto.CreateDeliveryRequest;
import com.klu.soa.dto.DeliveryPartnerRequest;
import com.klu.soa.dto.UpdateDeliveryStatusRequest;
import com.klu.soa.entity.Delivery;
import com.klu.soa.entity.DeliveryPartner;
import com.klu.soa.service.DeliveryService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {
	private final DeliveryService deliveryService;

	public DeliveryController(DeliveryService deliveryService) {
		this.deliveryService = deliveryService;
	}

	@PostMapping("/partner/me/profile")
	public ResponseEntity<DeliveryPartner> registerPartner(Authentication authentication,
			@Valid @RequestBody DeliveryPartnerRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(deliveryService.registerPartner(authentication.getName(), request));
	}

	@PatchMapping("/partner/me/availability")
	public DeliveryPartner setAvailability(Authentication authentication,
			@RequestParam boolean available) {
		return deliveryService.setAvailability(authentication.getName(), available);
	}

	@GetMapping("/partners/available")
	public List<DeliveryPartner> getAvailablePartners() {
		return deliveryService.getAvailablePartners();
	}

	@PostMapping
	public ResponseEntity<Delivery> assignDelivery(Authentication authentication,
			@Valid @RequestBody CreateDeliveryRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(deliveryService.createDelivery(authentication.getName(), request));
	}

	@GetMapping("/manufacturer/me")
	public List<Delivery> getManufacturerDeliveries(Authentication authentication) {
		return deliveryService.getManufacturerDeliveries(authentication.getName());
	}

	@GetMapping("/customer/me")
	public List<Delivery> getCustomerDeliveries(Authentication authentication) {
		return deliveryService.getCustomerDeliveries(authentication.getName());
	}

	@GetMapping("/partner/me")
	public List<Delivery> getPartnerDeliveries(Authentication authentication) {
		return deliveryService.getPartnerDeliveries(authentication.getName());
	}

	@PatchMapping("/{deliveryId}/status")
	public Delivery updateStatus(Authentication authentication, @PathVariable Long deliveryId,
			@Valid @RequestBody UpdateDeliveryStatusRequest request) {
		return deliveryService.updateStatus(deliveryId, authentication.getName(), request.status());
	}

	@GetMapping
	public List<Delivery> getAllDeliveries() {
		return deliveryService.getAllDeliveries();
	}
}
