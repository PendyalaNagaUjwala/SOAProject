package com.klu.soa.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.klu.soa.controller.PaymentController;
import com.klu.soa.dto.PaymentRequest;
import com.klu.soa.entity.PaymentTransaction;
import com.klu.soa.service.PaymentService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentController.class)
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = "app.jwt.secret=change-this-development-secret-key-to-a-long-random-value")
class PaymentControllerSecurityTest {

    private static final String SECRET = "change-this-development-secret-key-to-a-long-random-value";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        when(paymentService.getCustomerPayments("customer@example.com")).thenReturn(List.of());
        when(paymentService.getManufacturerPayments("manufacturer@example.com")).thenReturn(List.of());
        when(paymentService.getAllPayments()).thenReturn(List.of());

        PaymentTransaction payment = new PaymentTransaction();
        payment.setOrderId(99L);
        payment.setCustomerEmail("customer@example.com");
        payment.setManufacturerEmail("manufacturer@example.com");
        payment.setAmount(new BigDecimal("51.00"));
        payment.setCurrency("INR");
        when(paymentService.createPayment(any(PaymentRequest.class), eq("customer@example.com")))
                .thenReturn(payment);
    }

    @Test
    void customerCanCreatePaymentAndReadOwnPayments() throws Exception {
        String token = token("customer@example.com", "CUSTOMER");

        mockMvc.perform(post("/api/payments")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 51.00,
                                  "currency": "INR",
                                  "orderId": 99,
                                  "manufacturerEmail": "manufacturer@example.com"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/payments/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void manufacturerAndAdminCanReadTheirPaymentViews() throws Exception {
        mockMvc.perform(get("/api/payments/manufacturer/me")
                        .header("Authorization", bearer(
                                token("manufacturer@example.com", "MANUFACTURER"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/payments")
                        .header("Authorization", bearer(
                                token("admin@example.com", "ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void paymentEndpointsRejectIncorrectRoles() throws Exception {
        String customerToken = token("customer@example.com", "CUSTOMER");
        String manufacturerToken = token("manufacturer@example.com", "MANUFACTURER");

        mockMvc.perform(get("/api/payments/manufacturer/me")
                        .header("Authorization", bearer(customerToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/payments")
                        .header("Authorization", bearer(customerToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/payments")
                        .header("Authorization", bearer(manufacturerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 51.00,
                                  "currency": "INR",
                                  "orderId": 99,
                                  "manufacturerEmail": "manufacturer@example.com"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String token(String email, String role) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
