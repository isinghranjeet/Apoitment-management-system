package com.hospital.booking.dto;

public record DepartmentStatisticsView(Long specializationId, String name,
                                       long activeDoctors, long appointments) {
}
