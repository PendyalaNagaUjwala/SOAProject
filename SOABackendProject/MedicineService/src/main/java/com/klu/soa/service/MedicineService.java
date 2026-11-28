package com.klu.soa.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.klu.soa.dto.StockReservationRequest;
import com.klu.soa.dto.StockReservationResponse;
import com.klu.soa.dto.StockReleaseRequest;
import com.klu.soa.entity.Medicine;
import com.klu.soa.entity.StockReservation;
import com.klu.soa.repository.MedicineRepository;
import com.klu.soa.repository.StockReservationRepository;

@Service
public class MedicineService {

    private final MedicineRepository medicineRepository;
    private final StockReservationRepository reservationRepository;

    public MedicineService(MedicineRepository medicineRepository,
                           StockReservationRepository reservationRepository) {
        this.medicineRepository = medicineRepository;
        this.reservationRepository = reservationRepository;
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
        Optional<StockReservation> existingReservation =
                reservationRepository.findByOrderId(request.getOrderId());
        if (existingReservation.isPresent()) {
            StockReservation reservation = existingReservation.get();
            if (!reservation.getMedicineId().equals(id)
                    || !reservation.getQuantity().equals(request.getQuantity())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This order already has a different stock reservation");
            }
            if (reservation.isReleased()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock for this order has already been released");
            }
            return new StockReservationResponse(id, reservation.getUnitPrice(),
                    reservation.getRemainingStock(), reservation.getExpiryDate());
        }
        if (medicine.getStockQuantity() < request.getQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Insufficient stock for medicine " + id);
        }
        medicine.setStockQuantity(medicine.getStockQuantity() - request.getQuantity());
        medicineRepository.save(medicine);
        reservationRepository.save(new StockReservation(request.getOrderId(), id, request.getQuantity(),
                medicine.getPrice(), medicine.getExpiryDate(), medicine.getStockQuantity()));
        return new StockReservationResponse(id, medicine.getPrice(),
                medicine.getStockQuantity(), medicine.getExpiryDate());
    }

    @Transactional
    public void releaseStock(Long medicineId, StockReleaseRequest request) {
        Medicine medicine = medicineRepository.findWithLockById(medicineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));
        StockReservation reservation = reservationRepository.findByOrderId(request.orderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Stock reservation not found for order " + request.orderId()));
        if (!reservation.getMedicineId().equals(medicineId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order has a reservation for a different medicine");
        }
        if (!reservation.isReleased()) {
            medicine.setStockQuantity(medicine.getStockQuantity() + reservation.getQuantity());
            medicineRepository.save(medicine);
            reservation.setReleased(true);
            reservationRepository.save(reservation);
        }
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
