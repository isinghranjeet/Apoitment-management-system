package com.hospital.booking.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AvailabilityView(Long id, Long doctorId, LocalDate date, LocalTime startTime, LocalTime endTime) {
}
