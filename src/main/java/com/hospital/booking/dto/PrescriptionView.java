package com.hospital.booking.dto;

import java.time.Instant;

public record PrescriptionView(Long id, Long medicalRecordId, Long appointmentId, Long patientId,
                               Long doctorId, String diagnosis, String medicineName, String dosage,
                               String frequency, String duration, String instructions, Instant createdAt) {
}
