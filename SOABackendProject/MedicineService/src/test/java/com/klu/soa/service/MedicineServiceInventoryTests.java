package com.klu.soa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.klu.soa.dto.StockReservationRequest;
import com.klu.soa.dto.StockReleaseRequest;
import com.klu.soa.entity.Medicine;
import com.klu.soa.repository.MedicineRepository;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect")
@Import(MedicineService.class)
class MedicineServiceInventoryTests {
	@Autowired
	private MedicineService medicineService;

	@Autowired
	private MedicineRepository medicineRepository;

	@Test
	void reservationDecrementsStockOnceAndRetriesAreIdempotent() {
		Medicine medicine = medicineRepository.save(medicineWithStock(5));
		StockReservationRequest request = request(42L, 2);

		var first = medicineService.reserveStock(medicine.getId(), request);
		var retry = medicineService.reserveStock(medicine.getId(), request);

		assertEquals(3, first.remainingStock());
		assertEquals(3, retry.remainingStock());
		assertEquals(3, medicineRepository.findById(medicine.getId()).orElseThrow().getStockQuantity());
	}

	@Test
	void insufficientStockDoesNotChangeInventory() {
		Medicine medicine = medicineRepository.save(medicineWithStock(1));

		assertThrows(ResponseStatusException.class,
				() -> medicineService.reserveStock(medicine.getId(), request(43L, 2)));

		assertEquals(1, medicineRepository.findById(medicine.getId()).orElseThrow().getStockQuantity());
	}

	@Test
	void releasingCancelledOrderRestoresStockOnlyOnce() {
		Medicine medicine = medicineRepository.save(medicineWithStock(5));
		medicineService.reserveStock(medicine.getId(), request(44L, 2));

		medicineService.releaseStock(medicine.getId(), new StockReleaseRequest(44L));
		medicineService.releaseStock(medicine.getId(), new StockReleaseRequest(44L));

		assertEquals(5, medicineRepository.findById(medicine.getId()).orElseThrow().getStockQuantity());
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void concurrentOrdersCannotReserveTheSameLastUnit() throws Exception {
		Medicine medicine = medicineRepository.saveAndFlush(medicineWithStock(1));
		CountDownLatch start = new CountDownLatch(1);
		var executor = Executors.newFixedThreadPool(2);
		try {
			var first = executor.submit(() -> tryReserve(start, medicine.getId(), 45L));
			var second = executor.submit(() -> tryReserve(start, medicine.getId(), 46L));
			start.countDown();

			int successfulReservations = (first.get(10, TimeUnit.SECONDS) ? 1 : 0)
					+ (second.get(10, TimeUnit.SECONDS) ? 1 : 0);

			assertEquals(1, successfulReservations);
			assertEquals(0, medicineRepository.findById(medicine.getId()).orElseThrow().getStockQuantity());
		} finally {
			executor.shutdownNow();
		}
	}

	private boolean tryReserve(CountDownLatch start, Long medicineId, long orderId) throws InterruptedException {
		start.await();
		try {
			medicineService.reserveStock(medicineId, request(orderId, 1));
			return true;
		} catch (ResponseStatusException exception) {
			return false;
		}
	}

	private Medicine medicineWithStock(int stock) {
		Medicine medicine = new Medicine();
		medicine.setName("Test Medicine");
		medicine.setGenericName("Test Generic");
		medicine.setCategory("Test");
		medicine.setPrice(10.0);
		medicine.setStockQuantity(stock);
		medicine.setManufacturer("Test Manufacturer");
		medicine.setExpiryDate(LocalDate.now().plusYears(1));
		return medicine;
	}

	private StockReservationRequest request(long orderId, int quantity) {
		StockReservationRequest request = new StockReservationRequest();
		request.setOrderId(orderId);
		request.setQuantity(quantity);
		return request;
	}
}
