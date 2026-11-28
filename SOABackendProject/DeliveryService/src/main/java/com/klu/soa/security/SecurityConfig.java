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
						.requestMatchers(HttpMethod.GET, "/api/deliveries").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/api/deliveries/partner/me/profile").hasRole("DELIVERY_PARTNER")
						.requestMatchers(HttpMethod.PATCH, "/api/deliveries/partner/me/availability").hasRole("DELIVERY_PARTNER")
						.requestMatchers(HttpMethod.GET, "/api/deliveries/partners/available").hasAnyRole("MANUFACTURER", "ADMIN")
						.requestMatchers(HttpMethod.POST, "/api/deliveries").hasRole("MANUFACTURER")
						.requestMatchers(HttpMethod.GET, "/api/deliveries/manufacturer/me").hasRole("MANUFACTURER")
						.requestMatchers(HttpMethod.GET, "/api/deliveries/customer/me").hasRole("CUSTOMER")
						.requestMatchers(HttpMethod.GET, "/api/deliveries/partner/me").hasRole("DELIVERY_PARTNER")
						.requestMatchers(HttpMethod.PATCH, "/api/deliveries/{deliveryId}/status").hasRole("DELIVERY_PARTNER")
						.anyRequest().authenticated())
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}
}
