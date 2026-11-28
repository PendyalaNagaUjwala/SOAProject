package com.klu.soa.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klu.soa.entity.DeliveryPartner;
import com.klu.soa.service.DeliveryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/delivery-partners")
public class DeliveryPartnerController {
    private final DeliveryService deliveryService;

    public DeliveryPartnerController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping
    public List<DeliveryPartner> getPartners() {
        return deliveryService.getPartners();
    }

    @PostMapping
    public ResponseEntity<DeliveryPartner> addPartner(@Valid @RequestBody DeliveryPartner partner) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deliveryService.addPartner(partner));
    }

    @PatchMapping("/{id}/availability")
    public DeliveryPartner updateAvailability(@PathVariable Long id, @RequestParam boolean active) {
        return deliveryService.updatePartnerAvailability(id, active);
    }
}
