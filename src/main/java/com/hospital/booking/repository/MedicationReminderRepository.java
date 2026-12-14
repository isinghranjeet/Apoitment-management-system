package com.hospital.booking.repository;

import com.hospital.booking.entity.MedicationReminder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface MedicationReminderRepository extends JpaRepository<MedicationReminder, Long> {
    List<MedicationReminder> findByPatientIdOrderByReminderTimeAsc(Long patientId);
    Optional<MedicationReminder> findByIdAndPatientId(Long id, Long patientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select reminder from MedicationReminder reminder
            where reminder.active = true
              and reminder.startDate <= :date
              and reminder.endDate >= :date
              and reminder.reminderTime <= :time
              and (reminder.lastSentOn is null or reminder.lastSentOn < :date)
            """)
    List<MedicationReminder> findDueForUpdate(@Param("date") LocalDate date, @Param("time") LocalTime time);
}
