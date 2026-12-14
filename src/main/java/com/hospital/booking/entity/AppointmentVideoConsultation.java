package com.hospital.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "appointment_video_consultations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_video_consultation_appointment", columnNames = "appointment_id"),
        @UniqueConstraint(name = "uk_video_consultation_room", columnNames = "room_name")
})
@Getter
@Setter
@NoArgsConstructor
public class AppointmentVideoConsultation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @Column(name = "room_name", nullable = false, length = 80)
    private String roomName;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public AppointmentVideoConsultation(Appointment appointment, String roomName) {
        this.appointment = appointment;
        this.roomName = roomName;
    }
}
