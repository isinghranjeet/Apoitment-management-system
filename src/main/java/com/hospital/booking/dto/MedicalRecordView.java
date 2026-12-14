package com.hospital.booking.dto;

import java.time.Instant;

public record MedicalRecordView(Long id, Long appointmentId, Long patientId, Long doctorId,
                                String diagnosis, String consultationNotes, String treatmentPlan,
                                String followUpRecommendations, Instant createdAt) {
}
