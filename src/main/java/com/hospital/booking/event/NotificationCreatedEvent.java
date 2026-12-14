package com.hospital.booking.event;

public record NotificationCreatedEvent(String email, String phoneNumber, String title, String message) {
}
