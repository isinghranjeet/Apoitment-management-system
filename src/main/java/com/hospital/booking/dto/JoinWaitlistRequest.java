package com.hospital.booking.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record JoinWaitlistRequest(@NotNull Long doctorId, @NotNull LocalDate date) {
}
