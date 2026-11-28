package com.klu.soa.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.klu.soa.dto.StockReservationRequest;
import com.klu.soa.dto.StockReservationResponse;
import com.klu.soa.entity.Medicine;
import com.klu.soa.repository.MedicineRepository;

@Service
public class MedicineService {

    private final MedicineRepository medicineRepository;

    public MedicineService(MedicineRepository medicineRepository) {
        this.medicineRepository = medicineRepository;
    }

    public List<Medicine> getAllMedicines() {
        return medicineRepository.findAll();
    }

    public Optional<Medicine> getMedicineById(Long id) {
        return medicineRepository.findById(id);
    }

    public Medicine createMedicine(Medicine medicine) {
        return medicineRepository.save(medicine);
    }

    @Transactional
    public StockReservationResponse reserveStock(Long id, StockReservationRequest request) {
        Medicine medicine = medicineRepository.findWithLockById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Medicine not found"));
        if (medicine.getStockQuantity() < request.getQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Insufficient stock for medicine " + id);
        }
        medicine.setStockQuantity(medicine.getStockQuantity() - request.getQuantity());
        medicineRepository.save(medicine);
        return new StockReservationResponse(id, medicine.getPrice(), medicine.getStockQuantity(),
            medicine.getExpiryDate());
    }

    public Optional<Medicine> updateMedicine(Long id, Medicine medicineDetails) {
        return medicineRepository.findById(id).map(existing -> {
            existing.setName(medicineDetails.getName());
            existing.setGenericName(medicineDetails.getGenericName());
            existing.setCategory(medicineDetails.getCategory());
            existing.setPrice(medicineDetails.getPrice());
            existing.setStockQuantity(medicineDetails.getStockQuantity());
            existing.setManufacturer(medicineDetails.getManufacturer());
            existing.setExpiryDate(medicineDetails.getExpiryDate());
            return medicineRepository.save(existing);
        });
    }

    public boolean deleteMedicine(Long id) {
        if (!medicineRepository.existsById(id)) {
            return false;
        }
        medicineRepository.deleteById(id);
        return true;
    }
}
