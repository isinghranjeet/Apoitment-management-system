package com.hospital.booking.dto;

import jakarta.validation.constraints.NotNull;

public record UpdatePatientStatusRequest(@NotNull Boolean active) {
}
