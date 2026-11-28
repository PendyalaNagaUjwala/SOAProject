package com.klu.soa.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTests {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void customerRoleClaimWithoutPrefixCreatesCustomerAuthority() throws Exception {
        assertRoleClaimProducesAuthority("CUSTOMER", "ROLE_CUSTOMER");
    }

    @Test
    void customerRoleClaimWithPrefixDoesNotDuplicatePrefix() throws Exception {
        assertRoleClaimProducesAuthority("ROLE_CUSTOMER", "ROLE_CUSTOMER");
    }

    private void assertRoleClaimProducesAuthority(String roleClaim, String expectedAuthority)
            throws Exception {
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("customer@example.com");
        when(claims.get("role", String.class)).thenReturn(roleClaim);
        JwtService jwtService = mock(JwtService.class);
        when(jwtService.parseToken("test-token")).thenReturn(claims);

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer test-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) -> { };

        filter.doFilter(request, response, chain);

        assertEquals(expectedAuthority, SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().iterator().next().getAuthority());
        assertEquals(200, response.getStatus());
    }
}
