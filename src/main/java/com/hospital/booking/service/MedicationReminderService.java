package com.hospital.booking.service;

import com.hospital.booking.dto.CreateMedicationReminderRequest;
import com.hospital.booking.dto.MedicationReminderView;
import com.hospital.booking.entity.MedicationReminder;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.MedicationReminderRepository;
import com.hospital.booking.repository.PatientRepository;
import com.hospital.booking.repository.PrescriptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class MedicationReminderService {
    private static final long MAX_SCHEDULE_DAYS = 365;
    private final MedicationReminderRepository reminderRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PatientRepository patientRepository;
    private final NotificationService notificationService;

    public MedicationReminderService(MedicationReminderRepository reminderRepository,
                                     PrescriptionRepository prescriptionRepository,
                                     PatientRepository patientRepository,
                                     NotificationService notificationService) {
        this.reminderRepository = reminderRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.patientRepository = patientRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public MedicationReminderView create(Long patientUserId, Long prescriptionId,
                                         CreateMedicationReminderRequest request) {
        var prescription = prescriptionRepository.findById(prescriptionId)
                .filter(item -> item.getPatient().getId().equals(patientUserId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Prescription not found"));
        LocalDate today = LocalDate.now();
        if (request.startDate().isBefore(today) || request.endDate().isBefore(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a valid reminder date range starting today or later");
        }
        if (ChronoUnit.DAYS.between(request.startDate(), request.endDate()) >= MAX_SCHEDULE_DAYS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Medication reminders can be scheduled for up to 365 days");
        }
        var patient = patientRepository.findById(patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found"));
        var reminder = reminderRepository.save(new MedicationReminder(patient, prescription,
                request.reminderTime(), request.startDate(), request.endDate()));
        return toView(reminder);
    }

    @Transactional(readOnly = true)
    public List<MedicationReminderView> list(Long patientUserId) {
        return reminderRepository.findByPatientIdOrderByReminderTimeAsc(patientUserId)
                .stream().map(this::toView).toList();
    }

    @Transactional
    public void delete(Long patientUserId, Long reminderId) {
        MedicationReminder reminder = reminderRepository.findByIdAndPatientId(reminderId, patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Medication reminder not found"));
        reminderRepository.delete(reminder);
    }

    @Scheduled(fixedDelayString = "${app.medication-reminders.scan-delay-ms:60000}")
    @Transactional
    public void dispatchDueReminders() {
        dispatchDueRemindersAt(LocalDate.now(), LocalTime.now());
    }

    @Transactional
    public void dispatchDueRemindersAt(LocalDate date, LocalTime time) {
        for (MedicationReminder reminder : reminderRepository.findDueForUpdate(date, time)) {
            reminder.setLastSentOn(date);
            notificationService.notifyUser(reminder.getPatient().getId(), "MEDICATION_REMINDER",
                    "Medication reminder",
                    "Reminder: take " + reminder.getPrescription().getMedicineName()
                            + " (" + reminder.getPrescription().getDosage() + ") as prescribed.");
        }
    }

    private MedicationReminderView toView(MedicationReminder reminder) {
        var prescription = reminder.getPrescription();
        return new MedicationReminderView(reminder.getId(), prescription.getId(), prescription.getMedicineName(),
                prescription.getDosage(), prescription.getFrequency(), reminder.getReminderTime(),
                reminder.getStartDate(), reminder.getEndDate(), reminder.getLastSentOn());
    }
}
