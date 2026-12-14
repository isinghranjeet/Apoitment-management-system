package com.hospital.booking.dto;

public record PaymentOrderView(Long appointmentId, String keyId, String orderId, long amountPaise,
                               String currency, String status) {
}
