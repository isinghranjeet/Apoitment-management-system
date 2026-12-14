package com.hospital.booking.entity;

import com.hospital.booking.domain.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "appointment_payments", uniqueConstraints = {
        @UniqueConstraint(name = "uk_appointment_payment_id", columnNames = "appointment_id"),
        @UniqueConstraint(name = "uk_appointment_payment_order", columnNames = "provider_order_id"),
        @UniqueConstraint(name = "uk_appointment_payment_provider_payment", columnNames = "provider_payment_id")
})
@Getter
@Setter
@NoArgsConstructor
public class AppointmentPayment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @Column(name = "provider_order_id", nullable = false, length = 100)
    private String providerOrderId;

    @Column(name = "provider_payment_id", length = 100)
    private String providerPaymentId;

    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentStatus status = PaymentStatus.CREATED;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public AppointmentPayment(Appointment appointment, String providerOrderId, long amountPaise, String currency) {
        this.appointment = appointment;
        this.providerOrderId = providerOrderId;
        this.amountPaise = amountPaise;
        this.currency = currency;
    }
}
