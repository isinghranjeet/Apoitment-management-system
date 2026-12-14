package com.hospital.booking.dto;

import java.time.Instant;

public record MedicalReportView(Long id, String fileName, String contentType, long fileSize,
                                String description, Instant createdAt) {
}
