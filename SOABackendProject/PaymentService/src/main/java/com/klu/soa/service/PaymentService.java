package com.klu.soa.service;

import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.klu.soa.dto.PaymentRequest;
import com.klu.soa.entity.PaymentTransaction;
import com.klu.soa.repository.PaymentTransactionRepository;

@Service
public class PaymentService {
	private final PaymentTransactionRepository paymentRepository;

	public PaymentService(PaymentTransactionRepository paymentRepository) {
		this.paymentRepository = paymentRepository;
	}

	@Transactional
	public PaymentTransaction createPayment(PaymentRequest request, String customerEmail) {
		if (paymentRepository.findByOrderId(request.orderId()).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "A payment is already recorded for this order");
		}
		PaymentTransaction payment = new PaymentTransaction();
		payment.setOrderId(request.orderId());
		payment.setCustomerEmail(customerEmail.toLowerCase(Locale.ROOT));
		payment.setManufacturerEmail(request.manufacturerEmail().trim().toLowerCase(Locale.ROOT));
		payment.setAmount(request.amount());
		payment.setCurrency(request.currency());
		try {
			return paymentRepository.saveAndFlush(payment);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"A payment is already recorded for this order", exception);
		}
	}

	public List<PaymentTransaction> getCustomerPayments(String customerEmail) {
		return paymentRepository.findByCustomerEmailOrderByCreatedAtDesc(customerEmail.toLowerCase(Locale.ROOT));
	}

	public List<PaymentTransaction> getManufacturerPayments(String manufacturerEmail) {
		return paymentRepository.findByManufacturerEmailOrderByCreatedAtDesc(manufacturerEmail.toLowerCase(Locale.ROOT));
	}

	public List<PaymentTransaction> getAllPayments() {
		return paymentRepository.findAll();
	}
}
