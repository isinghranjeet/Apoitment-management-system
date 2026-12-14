package com.hospital.booking.service;

import com.hospital.booking.dto.JoinWaitlistRequest;
import com.hospital.booking.dto.WaitlistEntryView;
import com.hospital.booking.entity.Appointment;
import com.hospital.booking.entity.WaitlistEntry;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.AvailabilityRepository;
import com.hospital.booking.repository.DoctorRepository;
import com.hospital.booking.repository.PatientRepository;
import com.hospital.booking.repository.WaitlistEntryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class WaitlistService {
    private final WaitlistEntryRepository waitlistRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AvailabilityRepository availabilityRepository;
    private final NotificationService notificationService;

    public WaitlistService(WaitlistEntryRepository waitlistRepository, PatientRepository patientRepository,
                           DoctorRepository doctorRepository, AvailabilityRepository availabilityRepository,
                           NotificationService notificationService) {
        this.waitlistRepository = waitlistRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public WaitlistEntryView join(Long patientUserId, JoinWaitlistRequest request) {
        if (!request.date().isAfter(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Waitlist date must be in the future");
        }
        var doctor = doctorRepository.findById(request.doctorId())
                .filter(d -> d.isActive() && d.getUser().isEnabled())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active doctor not found"));
        var patient = patientRepository.findByUserId(patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found"));
        if (!availabilityRepository.findOpenSlots(doctor.getId(), request.date()).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Open appointment times are available for this date");
        }

        var existing = waitlistRepository.findByPatientIdAndDoctorIdAndRequestedDate(
                patient.getId(), doctor.getId(), request.date());
        if (existing.isPresent()) {
            WaitlistEntry entry = existing.get();
            if (entry.isActive()) {
                throw new ApiException(HttpStatus.CONFLICT, "You are already on this appointment waitlist");
            }
            entry.setActive(true);
            entry.setNotifiedAt(null);
            return toView(entry);
        }

        try {
            return toView(waitlistRepository.saveAndFlush(
                    new WaitlistEntry(patient, doctor, request.date())));
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "You are already on this appointment waitlist");
        }
    }

    @Transactional(readOnly = true)
    public List<WaitlistEntryView> forPatient(Long patientUserId) {
        return waitlistRepository.findByPatientIdAndActiveTrueOrderByCreatedAtDesc(patientUserId)
                .stream().map(this::toView).toList();
    }

    @Transactional
    public void leave(Long patientUserId, Long entryId) {
        WaitlistEntry entry = waitlistRepository.findByIdAndPatientIdAndActiveTrue(entryId, patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Waitlist entry not found"));
        entry.setActive(false);
    }

    @Transactional
    public void notifyAvailableSlot(Long doctorId, LocalDate date, LocalTime startTime, Appointment appointment) {
        List<WaitlistEntry> waiting = waitlistRepository
                .findByDoctorIdAndRequestedDateAndActiveTrue(doctorId, date);
        for (WaitlistEntry entry : waiting) {
            String doctorName = entry.getDoctor().getUser().getFirstName() + " "
                    + entry.getDoctor().getUser().getLastName();
            notificationService.notifyAppointment(entry.getPatient().getId(), appointment,
                    "WAITLIST_SLOT_AVAILABLE", "An appointment time opened",
                    "A time with Dr. " + doctorName + " opened on " + date + " at " + startTime
                            + ". Visit the doctor's profile to request it.");
            entry.setActive(false);
            entry.setNotifiedAt(Instant.now());
        }
    }

    private WaitlistEntryView toView(WaitlistEntry entry) {
        var doctor = entry.getDoctor();
        return new WaitlistEntryView(entry.getId(), doctor.getId(), doctor.getUser().getFirstName(),
                doctor.getUser().getLastName(), doctor.getSpecialization().getName(), entry.getRequestedDate(),
                entry.getCreatedAt(), entry.getNotifiedAt());
    }
}
