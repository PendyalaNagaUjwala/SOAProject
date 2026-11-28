package com.klu.soa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.klu.soa.dto.StockReservationRequest;
import com.klu.soa.entity.Medicine;
import com.klu.soa.entity.StockReservation;
import com.klu.soa.repository.MedicineRepository;
import com.klu.soa.repository.StockReservationRepository;

@ExtendWith(MockitoExtension.class)
class MedicineServiceTest {
    @Mock
    private MedicineRepository medicineRepository;

    @Mock
    private StockReservationRepository reservationRepository;

    @InjectMocks
    private MedicineService medicineService;

    @Test
    void reservationDecrementsStockAndReleaseRestoresIt() {
        Medicine medicine = new Medicine();
        medicine.setId(8L);
        medicine.setPrice(12.50);
        medicine.setStockQuantity(6);
        when(medicineRepository.findWithLockById(8L)).thenReturn(Optional.of(medicine));
        when(reservationRepository.findByReservationId("reservation-8")).thenReturn(Optional.empty());
        when(medicineRepository.save(any(Medicine.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reservationRepository.save(any(StockReservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        StockReservationRequest request = new StockReservationRequest();
        request.setQuantity(2);
        request.setReservationId("reservation-8");

        assertEquals(4, medicineService.reserveStock(8L, request).remainingStock());
        assertEquals(4, medicine.getStockQuantity());
        verify(medicineRepository).save(medicine);

        StockReservation reservation = new StockReservation();
        reservation.setReservationId("reservation-8");
        reservation.setMedicineId(8L);
        reservation.setQuantity(2);
        when(reservationRepository.findByReservationId("reservation-8"))
                .thenReturn(Optional.of(reservation));
        assertEquals(4, medicineService.reserveStock(8L, request).remainingStock());
        assertEquals(6, medicineService.releaseStock(8L, request).remainingStock());
        assertEquals(6, medicine.getStockQuantity());
        assertEquals(6, medicineService.releaseStock(8L, request).remainingStock());
        assertEquals(6, medicine.getStockQuantity());
    }
}
