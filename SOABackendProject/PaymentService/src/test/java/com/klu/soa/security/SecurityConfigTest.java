package com.klu.soa.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

class SecurityConfigTest {

    @Test
    void jwtFilterIsNotRegisteredOutsideSecurityChain() {
        SecurityConfig securityConfig = new SecurityConfig(mock(JwtAuthenticationFilter.class));

        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                securityConfig.jwtAuthenticationFilterRegistration();

        assertFalse(registration.isEnabled());
    }
}
