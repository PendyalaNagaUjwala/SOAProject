package com.klu.soa.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.klu.soa.entity.Medicine;

import jakarta.persistence.LockModeType;

@Repository
public interface MedicineRepository extends JpaRepository<Medicine, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select m from Medicine m where m.id = :id")
	Optional<Medicine> findWithLockById(@Param("id") Long id);
}
