package com.hospital.booking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookAppointmentRequest(@NotNull Long availabilityId, @Size(max = 1000) String reason) {
}
