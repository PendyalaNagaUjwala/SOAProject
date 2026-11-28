package com.klu.soa.security;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null) {
            if (!header.startsWith("Bearer ") || header.substring(7).isBlank()) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid Bearer token");
                return;
            }
            try {
                Claims claims = jwtService.parseToken(header.substring(7));
                String role = claims.get("role", String.class);
                if (claims.getSubject() == null || claims.getSubject().isBlank()
                        || role == null || role.isBlank()) {
                    throw new IllegalArgumentException("Required claims are missing");
                }
                String normalizedRole = role.trim().toUpperCase(Locale.ROOT);
                String authority = normalizedRole.startsWith("ROLE_")
                        ? normalizedRole
                        : "ROLE_" + normalizedRole;
                var authorities = List.of(new SimpleGrantedAuthority(authority));
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(claims.getSubject(), null, authorities));
            } catch (RuntimeException ignored) {
                SecurityContextHolder.clearContext();
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}