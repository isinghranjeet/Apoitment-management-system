package com.hospital.booking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateDoctorRequest(@NotNull Long specializationId,
                                  @Size(max = 80) String licenseNumber,
                                  @Size(max = 2000) String bio,
                                  @Min(0) @Max(80) Integer yearsExperience,
                                  Boolean active) {
}
