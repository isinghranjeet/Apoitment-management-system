package com.hospital.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "doctor_reviews",
        uniqueConstraints = @UniqueConstraint(name = "uk_doctor_review_appointment", columnNames = "appointment_id"),
        indexes = @Index(name = "idx_doctor_review_doctor_created", columnList = "doctor_id,created_at"))
@Getter
@Setter
@NoArgsConstructor
public class DoctorReview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Column(nullable = false)
    private int rating;

    @Column(length = 1000)
    private String feedback;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public DoctorReview(Appointment appointment, Patient patient, Doctor doctor, int rating, String feedback) {
        this.appointment = appointment;
        this.patient = patient;
        this.doctor = doctor;
        this.rating = rating;
        this.feedback = feedback;
    }
}
