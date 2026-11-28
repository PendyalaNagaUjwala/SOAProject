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
        Optional<StockReservation> existing = reservationRepository.findByReservationId(
                request.getReservationId());
        if (existing.isPresent()) {
            StockReservation reservation = existing.get();
            if (!reservation.getMedicineId().equals(id)
                    || !reservation.getQuantity().equals(request.getQuantity())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Reservation id was already used for a different stock request");
            }
            if (reservation.getStatus() == StockReservation.ReservationStatus.RELEASED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock reservation has already been released");
            }
            return new StockReservationResponse(id, medicine.getPrice(), medicine.getStockQuantity(),
                    medicine.getExpiryDate());
        }
        if (medicine.getStockQuantity() < request.getQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Insufficient stock for medicine " + id);
        }
        medicine.setStockQuantity(medicine.getStockQuantity() - request.getQuantity());
        medicineRepository.save(medicine);
        StockReservation reservation = new StockReservation();
        reservation.setReservationId(request.getReservationId());
        reservation.setMedicineId(id);
        reservation.setQuantity(request.getQuantity());
        reservationRepository.save(reservation);
        return new StockReservationResponse(id, medicine.getPrice(), medicine.getStockQuantity(),
            medicine.getExpiryDate());
    }

    @Transactional
    public StockReservationResponse releaseStock(Long id, StockReservationRequest request) {
        Medicine medicine = medicineRepository.findWithLockById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Medicine not found"));
        StockReservation reservation = reservationRepository.findByReservationId(request.getReservationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Stock reservation not found"));
        if (!reservation.getMedicineId().equals(id)
                || !reservation.getQuantity().equals(request.getQuantity())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Reservation details do not match the stock request");
        }
        if (reservation.getStatus() == StockReservation.ReservationStatus.RELEASED) {
            return new StockReservationResponse(id, medicine.getPrice(), medicine.getStockQuantity(),
                    medicine.getExpiryDate());
        }
        medicine.setStockQuantity(Math.addExact(medicine.getStockQuantity(), reservation.getQuantity()));
        reservation.setStatus(StockReservation.ReservationStatus.RELEASED);
        medicineRepository.save(medicine);
        reservationRepository.save(reservation);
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
