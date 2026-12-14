package com.hospital.booking.repository;

import com.hospital.booking.domain.AppointmentStatus;
import com.hospital.booking.entity.Appointment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPatientIdOrderByAvailabilityAvailableDateDescAvailabilityStartTimeDesc(Long patientId);
    List<Appointment> findByDoctorIdOrderByAvailabilityAvailableDateAscAvailabilityStartTimeAsc(Long doctorId);
    List<Appointment> findAllByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id and a.patient.id = :patientId")
    Optional<Appointment> findByIdAndPatientIdForUpdate(@Param("id") Long id, @Param("patientId") Long patientId);

    Optional<Appointment> findByIdAndPatientId(Long id, Long patientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id and a.doctor.id = :doctorId")
    Optional<Appointment> findByIdAndDoctorIdForUpdate(@Param("id") Long id, @Param("doctorId") Long doctorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findByIdForUpdate(@Param("id") Long id);

    boolean existsByAvailabilityId(Long availabilityId);
    boolean existsByDoctorIdAndPatientId(Long doctorId, Long patientId);
    long countByStatus(AppointmentStatus status);

    @Query("select count(a) from Appointment a where a.doctor.specialization.id = :specializationId")
    long countBySpecializationId(@Param("specializationId") Long specializationId);

    @Query("""
            select count(a) > 0 from Appointment a
            where a.doctor.id = :doctorId
              and a.status in (com.hospital.booking.domain.AppointmentStatus.PENDING,
                               com.hospital.booking.domain.AppointmentStatus.CONFIRMED)
              and a.availability.availableDate = :date
              and a.availability.startTime < :endTime
              and a.availability.endTime > :startTime
            """)
    boolean hasConflict(@Param("doctorId") Long doctorId, @Param("date") LocalDate date,
                        @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);

    @Query("""
            select count(a) > 0 from Appointment a
            where a.id <> :excludedAppointmentId
              and a.doctor.id = :doctorId
              and a.status in (com.hospital.booking.domain.AppointmentStatus.PENDING,
                               com.hospital.booking.domain.AppointmentStatus.CONFIRMED)
              and a.availability.availableDate = :date
              and a.availability.startTime < :endTime
              and a.availability.endTime > :startTime
            """)
    boolean hasConflictExcludingAppointment(@Param("doctorId") Long doctorId,
                                             @Param("date") LocalDate date,
                                             @Param("startTime") LocalTime startTime,
                                             @Param("endTime") LocalTime endTime,
                                             @Param("excludedAppointmentId") Long excludedAppointmentId);
}
