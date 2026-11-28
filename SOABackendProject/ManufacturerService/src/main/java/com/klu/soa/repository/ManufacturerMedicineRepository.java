package com.klu.soa.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.klu.soa.entity.ManufacturerMedicine;

public interface ManufacturerMedicineRepository extends JpaRepository<ManufacturerMedicine, Long> {
    List<ManufacturerMedicine> findByManufacturerId(Long manufacturerId);
}
