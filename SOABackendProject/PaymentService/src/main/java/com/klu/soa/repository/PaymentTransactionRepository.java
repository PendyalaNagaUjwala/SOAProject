package com.klu.soa.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.klu.soa.entity.PaymentTransaction;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
	List<PaymentTransaction> findByCustomerEmailOrderByCreatedAtDesc(String customerEmail);
	List<PaymentTransaction> findByManufacturerEmailOrderByCreatedAtDesc(String manufacturerEmail);
	Optional<PaymentTransaction> findByOrderId(Long orderId);
}
