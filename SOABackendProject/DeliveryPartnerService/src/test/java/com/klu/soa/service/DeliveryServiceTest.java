package com.klu.soa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.klu.soa.dto.AssignDeliveryRequest;
import com.klu.soa.entity.Delivery;
import com.klu.soa.entity.DeliveryPartner;
import com.klu.soa.repository.DeliveryPartnerRepository;
import com.klu.soa.repository.DeliveryRepository;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceTest {
    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DeliveryPartnerRepository partnerRepository;

    @InjectMocks
    private DeliveryService deliveryService;

    @Test
    void assignsActivePartnerAndCreatesTrackingNumber() {
        DeliveryPartner partner = new DeliveryPartner();
        partner.setId(3L);
        partner.setName("Local Courier");
        when(deliveryRepository.findByOrderId(12L)).thenReturn(Optional.empty());
        when(partnerRepository.findFirstByActiveTrueOrderByIdAsc()).thenReturn(Optional.of(partner));
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Delivery delivery = deliveryService.assign(new AssignDeliveryRequest(12L), "customer@example.com");

        assertEquals(12L, delivery.getOrderId());
        assertEquals(3L, delivery.getPartnerId());
        assertEquals("Local Courier", delivery.getPartnerName());
        assertEquals(Delivery.DeliveryStatus.ASSIGNED, delivery.getStatus());
        org.junit.jupiter.api.Assertions.assertTrue(delivery.getTrackingNumber().startsWith("APX-"));
    }
}
