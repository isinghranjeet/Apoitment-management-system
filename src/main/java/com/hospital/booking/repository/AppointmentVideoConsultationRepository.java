package com.hospital.booking.repository;

import com.hospital.booking.entity.AppointmentVideoConsultation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppointmentVideoConsultationRepository extends JpaRepository<AppointmentVideoConsultation, Long> {
    Optional<AppointmentVideoConsultation> findByAppointmentId(Long appointmentId);
}
