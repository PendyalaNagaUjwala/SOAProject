package com.klu.soa.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.klu.soa.entity.DeliveryPartner;
import jakarta.persistence.LockModeType;

public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Long> {
	Optional<DeliveryPartner> findByEmail(String email);
	List<DeliveryPartner> findByAvailableTrueOrderByFullNameAsc();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from DeliveryPartner p where p.email = :email")
	Optional<DeliveryPartner> findByEmailForUpdate(@Param("email") String email);
}
