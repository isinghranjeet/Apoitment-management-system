package com.hospital.booking.dto;

import java.time.Instant;

public record DoctorReviewView(Long id, Long appointmentId, int rating, String feedback, Instant createdAt) {
}
