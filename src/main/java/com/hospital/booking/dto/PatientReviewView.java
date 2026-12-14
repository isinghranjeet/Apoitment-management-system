package com.hospital.booking.dto;

import java.time.Instant;

public record PatientReviewView(Long appointmentId, Long doctorId, int rating, Instant createdAt) {
}
