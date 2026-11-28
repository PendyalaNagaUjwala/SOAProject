package com.klu.soa.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.klu.soa.dto.AssignDeliveryRequest;
import com.klu.soa.entity.Delivery;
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
    public Delivery assign(AssignDeliveryRequest request, String customerSubject) {
        Optional<Delivery> existing = deliveryRepository.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            Delivery delivery = existing.get();
            if (!delivery.getCustomerSubject().equals(customerSubject)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A delivery already exists for this order");
            }
            return delivery;
        }

        DeliveryPartner partner = partnerRepository.findFirstByActiveTrueOrderByIdAsc()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "No active delivery partners are available"));
        Delivery delivery = new Delivery();
        delivery.setOrderId(request.orderId());
        delivery.setCustomerSubject(customerSubject);
        delivery.setPartnerId(partner.getId());
        delivery.setPartnerName(partner.getName());
        delivery.setTrackingNumber("APX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        return deliveryRepository.save(delivery);
    }

    public Optional<Delivery> findByOrderId(Long orderId, String customerSubject, boolean administrator) {
        Optional<Delivery> delivery = deliveryRepository.findByOrderId(orderId);
        delivery.ifPresent(value -> {
            if (!administrator && !value.getCustomerSubject().equals(customerSubject)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Delivery does not belong to the authenticated customer");
            }
        });
        return delivery;
    }

    @Transactional
    public Delivery cancel(Long orderId, String customerSubject, boolean administrator) {
        Delivery delivery = deliveryRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Delivery not found for order " + orderId));
        if (!administrator && !delivery.getCustomerSubject().equals(customerSubject)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Delivery does not belong to the authenticated customer");
        }
        if (delivery.getStatus() != Delivery.DeliveryStatus.CANCELLED) {
            delivery.setStatus(Delivery.DeliveryStatus.CANCELLED);
            deliveryRepository.save(delivery);
        }
        return delivery;
    }

    @Transactional
    public Delivery updateStatus(Long id, Delivery.DeliveryStatus status) {
        Delivery delivery = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Delivery not found"));
        if (delivery.getStatus() == Delivery.DeliveryStatus.CANCELLED
                || delivery.getStatus() == Delivery.DeliveryStatus.DELIVERED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A completed or cancelled delivery cannot be updated");
        }
        delivery.setStatus(status);
        return deliveryRepository.save(delivery);
    }

    public List<DeliveryPartner> getPartners() {
        return partnerRepository.findAllByOrderByIdAsc();
    }

    @Transactional
    public DeliveryPartner addPartner(DeliveryPartner partner) {
        if (partnerRepository.existsByNameIgnoreCase(partner.getName().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Partner name already exists");
        }
        partner.setName(partner.getName().trim());
        return partnerRepository.save(partner);
    }

    @Transactional
    public DeliveryPartner updatePartnerAvailability(Long id, boolean active) {
        DeliveryPartner partner = partnerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Delivery partner not found"));
        partner.setActive(active);
        return partnerRepository.save(partner);
    }
}
