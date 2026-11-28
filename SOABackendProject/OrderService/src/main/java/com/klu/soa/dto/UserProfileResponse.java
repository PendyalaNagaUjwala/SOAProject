package com.klu.soa.dto;

public record UserProfileResponse(Long id, String fullName, String email, String phone, String role) {
}
