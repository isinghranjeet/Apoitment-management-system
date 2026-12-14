package com.hospital.booking.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record MedicationReminderView(Long id, Long prescriptionId, String medicineName, String dosage,
                                     String frequency, LocalTime reminderTime, LocalDate startDate,
                                     LocalDate endDate, LocalDate lastSentOn) {
}
