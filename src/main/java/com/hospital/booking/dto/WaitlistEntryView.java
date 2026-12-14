package com.hospital.booking.dto;

import java.time.Instant;
import java.time.LocalDate;

public record WaitlistEntryView(Long id, Long doctorId, String doctorFirstName, String doctorLastName,
                                String specialization, LocalDate date, Instant createdAt, Instant notifiedAt) {
}
