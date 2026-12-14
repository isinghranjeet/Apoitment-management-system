package com.hospital.booking.dto;

import java.time.LocalDate;

public record PatientView(Long id, String firstName, String lastName, String email,
                          LocalDate dateOfBirth, String phoneNumber, boolean active) {
}
