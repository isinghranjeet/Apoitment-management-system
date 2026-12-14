package com.hospital.booking.repository;

import com.hospital.booking.entity.AppointmentReschedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentRescheduleRepository extends JpaRepository<AppointmentReschedule, Long> {
    List<AppointmentReschedule> findByAppointmentIdOrderByChangedAtDesc(Long appointmentId);
}
