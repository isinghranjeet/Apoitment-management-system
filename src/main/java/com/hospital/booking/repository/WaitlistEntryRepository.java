package com.hospital.booking.repository;

import com.hospital.booking.entity.WaitlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, Long> {
    List<WaitlistEntry> findByDoctorIdAndRequestedDateAndActiveTrue(Long doctorId, LocalDate requestedDate);
    List<WaitlistEntry> findByPatientIdAndActiveTrueOrderByCreatedAtDesc(Long patientId);
    Optional<WaitlistEntry> findByIdAndPatientIdAndActiveTrue(Long id, Long patientId);
    Optional<WaitlistEntry> findByPatientIdAndDoctorIdAndRequestedDate(Long patientId, Long doctorId,
                                                                       LocalDate requestedDate);
}
