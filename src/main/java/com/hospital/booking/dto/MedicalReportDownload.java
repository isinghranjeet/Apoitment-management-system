package com.hospital.booking.dto;

import org.springframework.core.io.Resource;

public record MedicalReportDownload(Resource resource, String fileName, String contentType, long fileSize) {
}
