package com.hospital.booking.dto;

import com.hospital.booking.domain.AppointmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentView(Long id, AppointmentStatus status, LocalDate date, LocalTime startTime,
                              LocalTime endTime, String reason, Instant createdAt,
                              Long doctorId, String doctorFirstName, String doctorLastName,
                              String specialization, Long patientId, String patientFirstName,
                              String patientLastName, String patientEmail) {
}
