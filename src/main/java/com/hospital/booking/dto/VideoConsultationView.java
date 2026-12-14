package com.hospital.booking.dto;

import java.time.Instant;

public record VideoConsultationView(Long appointmentId, String joinUrl, Instant createdAt) {
}
