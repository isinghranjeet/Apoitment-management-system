package com.hospital.booking.dto;

public record DoctorView(Long id, String firstName, String lastName, String email,
                         String specialization, String licenseNumber, String bio, Integer yearsExperience, boolean active) {
}
