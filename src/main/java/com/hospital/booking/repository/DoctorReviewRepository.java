package com.hospital.booking.repository;

import com.hospital.booking.entity.DoctorReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorReviewRepository extends JpaRepository<DoctorReview, Long> {
    List<DoctorReview> findByDoctorIdOrderByCreatedAtDesc(Long doctorId);
    List<DoctorReview> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    Optional<DoctorReview> findByAppointmentId(Long appointmentId);
}
