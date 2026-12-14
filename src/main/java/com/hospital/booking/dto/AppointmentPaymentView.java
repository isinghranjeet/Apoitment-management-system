package com.hospital.booking.dto;

import com.hospital.booking.domain.PaymentStatus;

import java.time.Instant;

public record AppointmentPaymentView(Long appointmentId, PaymentStatus status, long amountPaise,
                                     String currency, String orderId, Instant paidAt) {
}
