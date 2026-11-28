package com.klu.soa.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "test-secret-key-with-at-least-32-characters", 60_000);

    @Test
    void generatedTokenContainsSubjectAndRole() {
        String token = jwtService.generateToken("customer@example.com", "CUSTOMER");

        assertEquals("customer@example.com", jwtService.parseToken(token).getSubject());
        assertEquals("CUSTOMER", jwtService.parseToken(token).get("role", String.class));
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken("customer@example.com", "CUSTOMER");

        assertThrows(RuntimeException.class, () -> jwtService.parseToken(token + "tampered"));
    }
}
