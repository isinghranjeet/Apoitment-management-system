package com.hospital.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateMedicalRecordRequest(
        @NotBlank @Size(max = 2000) String diagnosis,
        @NotBlank @Size(max = 10000) String consultationNotes,
        @Size(max = 5000) String treatmentPlan,
        @Size(max = 2000) String followUpRecommendations) {
}
