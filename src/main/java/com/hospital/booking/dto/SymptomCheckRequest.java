package com.hospital.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SymptomCheckRequest(
        @NotBlank @Size(max = 2000) String symptoms) {
}
