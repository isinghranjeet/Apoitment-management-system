package com.hospital.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "appointment_waitlist_entries",
        uniqueConstraints = @UniqueConstraint(name = "uk_waitlist_patient_doctor_date",
                columnNames = {"patient_id", "doctor_id", "requested_date"}),
        indexes = @Index(name = "idx_waitlist_doctor_date_active",
                columnList = "doctor_id,requested_date,active"))
@Getter
@Setter
@NoArgsConstructor
public class WaitlistEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Column(name = "requested_date", nullable = false)
    private LocalDate requestedDate;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "notified_at")
    private Instant notifiedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public WaitlistEntry(Patient patient, Doctor doctor, LocalDate requestedDate) {
        this.patient = patient;
        this.doctor = doctor;
        this.requestedDate = requestedDate;
        this.active = true;
    }
}
