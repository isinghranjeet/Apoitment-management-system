package com.hospital.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "appointment_reschedule_history",
        indexes = @Index(name = "idx_reschedule_appointment", columnList = "appointment_id"))
@Getter
@Setter
@NoArgsConstructor
public class AppointmentReschedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "previous_availability_id", nullable = false)
    private DoctorAvailability previousAvailability;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "new_availability_id", nullable = false)
    private DoctorAvailability newAvailability;

    @Column(nullable = false, updatable = false)
    private Instant changedAt;

    @PrePersist
    void onCreate() {
        changedAt = Instant.now();
    }

    public AppointmentReschedule(Appointment appointment, DoctorAvailability previousAvailability,
                                 DoctorAvailability newAvailability) {
        this.appointment = appointment;
        this.previousAvailability = previousAvailability;
        this.newAvailability = newAvailability;
    }
}
