package com.hospital.booking.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentRescheduleView(Long id, LocalDate previousDate, LocalTime previousStartTime,
                                        LocalTime previousEndTime, LocalDate newDate,
                                        LocalTime newStartTime, LocalTime newEndTime, Instant changedAt) {
}
