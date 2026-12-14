package com.hospital.booking.dto;

public record SymptomCheckResponse(String generalGuidance, String recommendedSpecialization,
                                   String recommendationReason, String disclaimer) {
}
