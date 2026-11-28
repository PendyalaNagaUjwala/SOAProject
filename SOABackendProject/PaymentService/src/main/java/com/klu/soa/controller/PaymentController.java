package com.klu.soa.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.klu.soa.dto.PaymentRequest;
import com.klu.soa.entity.PaymentTransaction;
import com.klu.soa.service.PaymentService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@PostMapping
	public ResponseEntity<PaymentTransaction> createPayment(@Valid @RequestBody PaymentRequest request,
			Authentication authentication) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(paymentService.createPayment(request, authentication.getName()));
	}

	@GetMapping("/me")
	public List<PaymentTransaction> getMyPayments(Authentication authentication) {
		return paymentService.getCustomerPayments(authentication.getName());
	}

	@GetMapping("/manufacturer/me")
	public List<PaymentTransaction> getManufacturerPayments(Authentication authentication) {
		return paymentService.getManufacturerPayments(authentication.getName());
	}

	@GetMapping
	public List<PaymentTransaction> getAllPayments() {
		return paymentService.getAllPayments();
	}
}
