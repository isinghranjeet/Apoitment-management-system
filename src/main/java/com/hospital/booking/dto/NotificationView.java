package com.hospital.booking.dto;

import java.time.Instant;

public record NotificationView(Long id, String notificationType, String title, String message,
                              Long appointmentId, Instant createdAt, Instant readAt) {
}
