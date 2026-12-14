package com.hospital.booking.repository;

import com.hospital.booking.entity.AppointmentPayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppointmentPaymentRepository extends JpaRepository<AppointmentPayment, Long> {
    Optional<AppointmentPayment> findByAppointmentId(Long appointmentId);
    Optional<AppointmentPayment> findByAppointmentIdAndAppointmentPatientId(Long appointmentId, Long patientId);
}
