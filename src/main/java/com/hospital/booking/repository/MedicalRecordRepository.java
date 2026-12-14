package com.hospital.booking.repository;

import com.hospital.booking.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByPatientIdOrderByCreatedAtDesc(Long patientId);

    List<MedicalRecord> findByDoctorIdAndPatientIdOrderByCreatedAtDesc(Long doctorId, Long patientId);

    Optional<MedicalRecord> findByAppointmentId(Long appointmentId);
}
