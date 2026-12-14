package com.hospital.booking.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, UserView user) {
}
