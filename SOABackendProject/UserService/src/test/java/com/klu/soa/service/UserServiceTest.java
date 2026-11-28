package com.klu.soa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.klu.soa.dto.AuthResponse;
import com.klu.soa.dto.SignupRequest;
import com.klu.soa.entity.User;
import com.klu.soa.repository.UserOrderRepository;
import com.klu.soa.repository.UserRepository;
import com.klu.soa.security.JwtService;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserOrderRepository userOrderRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, userOrderRepository, jwtService, passwordEncoder);
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("CustomerPass123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User savedUser = invocation.getArgument(0);
            savedUser.setId(11L);
            return savedUser;
        });
    }

    @Test
    void signupReturnsCustomerJwt() {
        when(jwtService.generateToken("customer@example.com", "CUSTOMER")).thenReturn("customer-jwt");

        AuthResponse response = userService.signup(signupRequest());

        assertEquals(11L, response.getUserId());
        assertEquals("CUSTOMER", response.getRole());
        assertEquals("customer-jwt", response.getToken());
        verify(jwtService).generateToken("customer@example.com", "CUSTOMER");
    }

    @Test
    void deliveryPartnerSignupReturnsJwt() {
        when(jwtService.generateToken("customer@example.com", "DELIVERY_PARTNER"))
                .thenReturn("delivery-partner-jwt");

        AuthResponse response = userService.signupDeliveryPartner(signupRequest());

        assertEquals("DELIVERY_PARTNER", response.getRole());
        assertEquals("delivery-partner-jwt", response.getToken());
        assertNotNull(response.getToken());
        verify(jwtService).generateToken("customer@example.com", "DELIVERY_PARTNER");
    }

    private SignupRequest signupRequest() {
        SignupRequest request = new SignupRequest();
        request.setFullName("Test Customer");
        request.setEmail("customer@example.com");
        request.setPhone("9876543210");
        request.setPassword("CustomerPass123");
        return request;
    }
}
