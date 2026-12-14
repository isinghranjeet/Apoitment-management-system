package com.hospital.booking.dto;

import java.util.List;
import java.util.Map;

public record AdminReportView(long patients, long doctors, long activeDoctors,
                              long appointments, Map<String, Long> appointmentsByStatus,
                              List<DepartmentStatisticsView> departments) {
}
