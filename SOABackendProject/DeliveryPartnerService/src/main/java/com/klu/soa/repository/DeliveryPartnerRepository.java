package com.klu.soa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.klu.soa.entity.DeliveryPartner;

public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Long> {
    Optional<DeliveryPartner> findFirstByActiveTrueOrderByIdAsc();
    List<DeliveryPartner> findAllByOrderByIdAsc();
    boolean existsByNameIgnoreCase(String name);
}
