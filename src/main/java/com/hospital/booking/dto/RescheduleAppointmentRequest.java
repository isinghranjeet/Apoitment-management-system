package com.hospital.booking.dto;

import jakarta.validation.constraints.NotNull;

public record RescheduleAppointmentRequest(@NotNull Long availabilityId) {
}
