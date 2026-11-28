package com.klu.soa.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/manufacturers").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/manufacturers").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/manufacturers/{id}").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/manufacturers/{id}").hasRole("ADMIN")
                .requestMatchers("/api/manufacturers/me", "/api/manufacturers/me/**").hasRole("MANUFACTURER")
                .requestMatchers("/api/manufacturers/{id}/medicines", "/api/manufacturers/{id}/medicines/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
