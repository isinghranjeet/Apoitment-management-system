package com.hospital.booking.repository;

import com.hospital.booking.entity.PatientMedicalReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PatientMedicalReportRepository extends JpaRepository<PatientMedicalReport, Long> {
    List<PatientMedicalReport> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    Optional<PatientMedicalReport> findByIdAndPatientId(Long id, Long patientId);
}
