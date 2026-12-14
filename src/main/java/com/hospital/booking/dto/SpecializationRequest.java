package com.hospital.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SpecializationRequest(@NotBlank @Size(max = 100) String name,
                                   @Size(max = 500) String description) {
}
