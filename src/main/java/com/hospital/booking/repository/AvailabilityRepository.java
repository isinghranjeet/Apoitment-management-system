package com.hospital.booking.repository;

import com.hospital.booking.entity.DoctorAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface AvailabilityRepository extends JpaRepository<DoctorAvailability, Long> {
    @Query("""
            select a from DoctorAvailability a
            where a.doctor.id = :doctorId and a.availableDate = :date
              and not exists (
                select ap.id from Appointment ap
                where ap.availability.id = a.id
                  and ap.status in (com.hospital.booking.domain.AppointmentStatus.PENDING,
                                    com.hospital.booking.domain.AppointmentStatus.CONFIRMED)
              )
            order by a.startTime
            """)
    List<DoctorAvailability> findOpenSlots(@Param("doctorId") Long doctorId, @Param("date") LocalDate date);

    @Query("""
            select a from DoctorAvailability a
            where a.availableDate between :fromDate and :toDate
              and a.doctor.active = true
              and (:specialization is null or lower(a.doctor.specialization.name) = lower(:specialization))
              and not exists (
                select ap.id from Appointment ap
                where ap.availability.id = a.id
                  and ap.status in (com.hospital.booking.domain.AppointmentStatus.PENDING,
                                    com.hospital.booking.domain.AppointmentStatus.CONFIRMED)
              )
            order by a.availableDate, a.startTime
            """)
    List<DoctorAvailability> findOpenSuggestions(@Param("fromDate") LocalDate fromDate,
                                                  @Param("toDate") LocalDate toDate,
                                                  @Param("specialization") String specialization);

    Optional<DoctorAvailability> findByIdAndDoctorId(Long id, Long doctorId);

    @Query("""
            select count(a) > 0 from DoctorAvailability a
            where a.doctor.id = :doctorId and a.availableDate = :date
              and a.startTime < :endTime and a.endTime > :startTime
            """)
    boolean hasOverlappingAvailability(@Param("doctorId") Long doctorId, @Param("date") LocalDate date,
                                       @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);
}
