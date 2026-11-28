package com.klu.soa.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.klu.soa.dto.CreateDeliveryRequest;
import com.klu.soa.dto.DeliveryPartnerRequest;
import com.klu.soa.entity.Delivery;
import com.klu.soa.entity.Delivery.DeliveryStatus;
import com.klu.soa.entity.DeliveryPartner;
import com.klu.soa.repository.DeliveryPartnerRepository;
import com.klu.soa.repository.DeliveryRepository;

@Service
public class DeliveryService {
	private final DeliveryRepository deliveryRepository;
	private final DeliveryPartnerRepository partnerRepository;

	public DeliveryService(DeliveryRepository deliveryRepository,
			DeliveryPartnerRepository partnerRepository) {
		this.deliveryRepository = deliveryRepository;
		this.partnerRepository = partnerRepository;
	}

	@Transactional
	public DeliveryPartner registerPartner(String email, DeliveryPartnerRequest request) {
		String normalizedEmail = normalize(email);
		if (partnerRepository.findByEmail(normalizedEmail).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Delivery partner profile already exists");
		}
		DeliveryPartner partner = new DeliveryPartner();
		partner.setEmail(normalizedEmail);
		partner.setFullName(request.fullName().trim());
		partner.setPhone(request.phone().trim());
		partner.setVehicleType(request.vehicleType().trim());
		try {
			return partnerRepository.saveAndFlush(partner);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Delivery partner profile already exists", exception);
		}
	}

	public List<DeliveryPartner> getAvailablePartners() {
		return partnerRepository.findByAvailableTrueOrderByFullNameAsc();
	}

	@Transactional
	public DeliveryPartner setAvailability(String email, boolean available) {
		String normalizedEmail = normalize(email);
		DeliveryPartner partner = partnerRepository.findByEmailForUpdate(normalizedEmail)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Create your delivery partner profile first"));
		if (available && deliveryRepository.existsByDeliveryPartnerEmailAndStatusIn(normalizedEmail,
				List.of(DeliveryStatus.ASSIGNED, DeliveryStatus.PICKED_UP, DeliveryStatus.OUT_FOR_DELIVERY))) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Cannot become available while you have an active delivery");
		}
		partner.setAvailable(available);
		return partnerRepository.save(partner);
	}

	@Transactional
	public Delivery createDelivery(String manufacturerEmail, CreateDeliveryRequest request) {
		String partnerEmail = normalize(request.deliveryPartnerEmail());
		if (deliveryRepository.findByOrderId(request.orderId()).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "A delivery is already assigned to this order");
		}
		DeliveryPartner partner = partnerRepository.findByEmailForUpdate(partnerEmail)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Delivery partner profile not found"));
		if (!partner.isAvailable()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Delivery partner is not available");
		}

		partner.setAvailable(false);
		partnerRepository.save(partner);

		Delivery delivery = new Delivery();
		delivery.setOrderId(request.orderId());
		delivery.setManufacturerEmail(normalize(manufacturerEmail));
		delivery.setCustomerEmail(normalize(request.customerEmail()));
		delivery.setDeliveryAddress(request.deliveryAddress().trim());
		delivery.setDeliveryPartner(partner);
		try {
			return deliveryRepository.saveAndFlush(delivery);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"A delivery is already assigned to this order", exception);
		}
	}

	@Transactional
	public Delivery updateStatus(Long deliveryId, String partnerEmail, DeliveryStatus nextStatus) {
		Delivery delivery = deliveryRepository.findById(deliveryId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery not found"));
		if (!delivery.getDeliveryPartner().getEmail().equalsIgnoreCase(partnerEmail)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"This delivery is assigned to another delivery partner");
		}

		DeliveryStatus expected = switch (delivery.getStatus()) {
			case ASSIGNED -> DeliveryStatus.PICKED_UP;
			case PICKED_UP -> DeliveryStatus.OUT_FOR_DELIVERY;
			case OUT_FOR_DELIVERY -> DeliveryStatus.DELIVERED;
			default -> null;
		};
		if (nextStatus != expected) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Invalid delivery status transition from " + delivery.getStatus());
		}
		delivery.setStatus(nextStatus);
		if (nextStatus == DeliveryStatus.DELIVERED) {
			delivery.setDeliveredAt(Instant.now());
			DeliveryPartner partner = partnerRepository.findByEmailForUpdate(normalize(partnerEmail))
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
							"Delivery partner profile not found"));
			partner.setAvailable(true);
			partnerRepository.save(partner);
		}
		return deliveryRepository.save(delivery);
	}

	public List<Delivery> getManufacturerDeliveries(String email) {
		return deliveryRepository.findByManufacturerEmailOrderByAssignedAtDesc(normalize(email));
	}

	public List<Delivery> getCustomerDeliveries(String email) {
		return deliveryRepository.findByCustomerEmailOrderByAssignedAtDesc(normalize(email));
	}

	public List<Delivery> getPartnerDeliveries(String email) {
		return deliveryRepository.findByDeliveryPartnerEmailOrderByAssignedAtDesc(normalize(email));
	}

	public List<Delivery> getAllDeliveries() {
		return deliveryRepository.findAll();
	}

	private String normalize(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
