package com.klu.apigateway;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController

public class FallbackController {
	@GetMapping("/fallback/users")
	public ResponseEntity<Map<String, String>> usersFallback() {
		return fallback("User service is temporarily unavailable");
	}

	@GetMapping("/fallback/medicines")
	public ResponseEntity<Map<String, String>> medicinesFallback() {
		return fallback("Medicine service is temporarily unavailable");
	}

	@GetMapping("/fallback/orders")
	public ResponseEntity<Map<String, String>> ordersFallback() {
		return fallback("Order service is temporarily unavailable");
	}

	@RequestMapping("/fallback/payments")
	public ResponseEntity<Map<String, String>> paymentsFallback() {
		return fallback("Payment service is temporarily unavailable");
	}

	@RequestMapping("/fallback/deliveries")
	public ResponseEntity<Map<String, String>> deliveriesFallback() {
		return fallback("Delivery service is temporarily unavailable");
	}

	private ResponseEntity<Map<String, String>> fallback(String message) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(Map.of("error", message, "status", "SERVICE_UNAVAILABLE"));
	}
}
