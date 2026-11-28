package com.klu.soa.dto;

public record ApiResponse<T>(String message, T data) {
}
