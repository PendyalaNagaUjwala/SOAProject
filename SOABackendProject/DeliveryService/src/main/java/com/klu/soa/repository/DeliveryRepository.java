package com.klu.soa.repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import com.klu.soa.entity.Delivery;
import com.klu.soa.entity.Delivery.DeliveryStatus;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
	Optional<Delivery> findByOrderId(Long orderId);
	List<Delivery> findByManufacturerEmailOrderByAssignedAtDesc(String email);
	List<Delivery> findByCustomerEmailOrderByAssignedAtDesc(String email);
	List<Delivery> findByDeliveryPartnerEmailOrderByAssignedAtDesc(String email);
	boolean existsByDeliveryPartnerEmailAndStatusIn(String email, Collection<DeliveryStatus> statuses);
}
