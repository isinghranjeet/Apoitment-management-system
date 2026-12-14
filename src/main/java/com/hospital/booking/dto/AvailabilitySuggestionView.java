package com.hospital.booking.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AvailabilitySuggestionView(Long availabilityId, Long doctorId, String doctorFirstName,
                                         String doctorLastName, String specialization,
                                         LocalDate date, LocalTime startTime, LocalTime endTime) {
}
