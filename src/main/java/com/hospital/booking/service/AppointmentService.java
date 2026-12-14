package com.hospital.booking.service;

import com.hospital.booking.domain.AppointmentStatus;
import com.hospital.booking.dto.AppointmentView;
import com.hospital.booking.dto.AppointmentRescheduleView;
import com.hospital.booking.dto.BookAppointmentRequest;
import com.hospital.booking.dto.RescheduleAppointmentRequest;
import com.hospital.booking.entity.Appointment;
import com.hospital.booking.entity.AppointmentReschedule;
import com.hospital.booking.entity.Doctor;
import com.hospital.booking.entity.Patient;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.AppointmentRepository;
import com.hospital.booking.repository.AppointmentRescheduleRepository;
import com.hospital.booking.repository.AvailabilityRepository;
import com.hospital.booking.repository.DoctorRepository;
import com.hospital.booking.repository.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final AvailabilityRepository availabilityRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRescheduleRepository rescheduleRepository;
    private final NotificationService notificationService;
    private final WaitlistService waitlistService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              AvailabilityRepository availabilityRepository,
                              DoctorRepository doctorRepository, PatientRepository patientRepository,
                              AppointmentRescheduleRepository rescheduleRepository,
                              NotificationService notificationService, WaitlistService waitlistService) {
        this.appointmentRepository = appointmentRepository;
        this.availabilityRepository = availabilityRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.rescheduleRepository = rescheduleRepository;
        this.notificationService = notificationService;
        this.waitlistService = waitlistService;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentView book(Long patientUserId, BookAppointmentRequest request) {
        var availability = availabilityRepository.findById(request.availabilityId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Availability slot not found"));
        Doctor doctor = doctorRepository.findByIdForUpdate(availability.getDoctor().getId())
                .filter(Doctor::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active doctor not found"));
        Patient patient = patientRepository.findByUserId(patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found"));

        LocalDateTime start = LocalDateTime.of(availability.getAvailableDate(), availability.getStartTime());
        if (!start.isAfter(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "The selected appointment slot is no longer available");
        }
        if (appointmentRepository.hasConflict(doctor.getId(), availability.getAvailableDate(),
                availability.getStartTime(), availability.getEndTime())) {
            throw new ApiException(HttpStatus.CONFLICT, "The doctor already has an appointment at this time");
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAvailability(availability);
        appointment.setReason(request.reason());
        appointment.setStatus(AppointmentStatus.PENDING);
        Appointment saved = appointmentRepository.save(appointment);
        String message = notificationService.appointmentMessage("Appointment requested for", saved);
        notificationService.notifyAppointment(patientUserId, saved, "APPOINTMENT_BOOKED",
                "Appointment requested", message);
        notificationService.notifyAppointment(doctor.getId(), saved, "APPOINTMENT_BOOKED",
                "New appointment request", message);
        return toView(saved);
    }

    @Transactional(readOnly = true)
    public List<AppointmentView> patientHistory(Long patientUserId) {
        Patient patient = patientRepository.findByUserId(patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found"));
        return appointmentRepository.findByPatientIdOrderByAvailabilityAvailableDateDescAvailabilityStartTimeDesc(patient.getId())
                .stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentView> doctorAppointments(Long doctorUserId) {
        return appointmentRepository.findByDoctorIdOrderByAvailabilityAvailableDateAscAvailabilityStartTimeAsc(doctorUserId)
                .stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentView> allAppointments() {
        return appointmentRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toView).toList();
    }

    @Transactional
    public AppointmentView cancelByPatient(Long patientUserId, Long appointmentId) {
        Appointment appointment = appointmentRepository.findByIdAndPatientIdForUpdate(appointmentId, patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        if (appointment.getStatus() != AppointmentStatus.PENDING
                && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only pending or confirmed appointments can be cancelled");
        }
        LocalDateTime start = LocalDateTime.of(appointment.getAvailability().getAvailableDate(),
                appointment.getAvailability().getStartTime());
        if (start.isBefore(LocalDateTime.now().plusHours(24))) {
            throw new ApiException(HttpStatus.CONFLICT, "Appointments can only be cancelled at least 24 hours in advance");
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        notificationService.notifyAppointment(appointment.getDoctor().getId(), appointment,
                "APPOINTMENT_CANCELLED", "Appointment cancelled",
                notificationService.appointmentMessage("An appointment was cancelled for", appointment));
        waitlistService.notifyAvailableSlot(appointment.getDoctor().getId(),
                appointment.getAvailability().getAvailableDate(), appointment.getAvailability().getStartTime(),
                appointment);
        return toView(appointment);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentView rescheduleByPatient(Long patientUserId, Long appointmentId,
                                               RescheduleAppointmentRequest request) {
        Appointment appointment = appointmentRepository.findByIdAndPatientIdForUpdate(appointmentId, patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        if (appointment.getStatus() != AppointmentStatus.PENDING
                && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only pending or confirmed appointments can be rescheduled");
        }

        var previousAvailability = appointment.getAvailability();
        LocalDateTime previousStart = LocalDateTime.of(previousAvailability.getAvailableDate(),
                previousAvailability.getStartTime());
        if (previousStart.isBefore(LocalDateTime.now().plusHours(24))) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Appointments can only be rescheduled at least 24 hours in advance");
        }

        var nextAvailability = availabilityRepository.findById(request.availabilityId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Availability slot not found"));
        if (!nextAvailability.getDoctor().getId().equals(appointment.getDoctor().getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "An appointment can only be rescheduled with the same doctor");
        }
        if (nextAvailability.getId().equals(previousAvailability.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a different appointment slot");
        }

        Doctor doctor = doctorRepository.findByIdForUpdate(appointment.getDoctor().getId())
                .filter(Doctor::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active doctor not found"));
        LocalDateTime nextStart = LocalDateTime.of(nextAvailability.getAvailableDate(),
                nextAvailability.getStartTime());
        if (!nextStart.isAfter(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "The selected appointment slot is no longer available");
        }
        if (appointmentRepository.hasConflictExcludingAppointment(doctor.getId(),
                nextAvailability.getAvailableDate(), nextAvailability.getStartTime(),
                nextAvailability.getEndTime(), appointmentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "The doctor already has an appointment at this time");
        }

        rescheduleRepository.save(new AppointmentReschedule(appointment, previousAvailability, nextAvailability));
        appointment.setAvailability(nextAvailability);
        appointment.setStatus(AppointmentStatus.PENDING);
        notificationService.notifyAppointment(patientUserId, appointment, "APPOINTMENT_RESCHEDULED",
                "Appointment time updated",
                notificationService.appointmentMessage("Your appointment is now scheduled for", appointment));
        notificationService.notifyAppointment(doctor.getId(), appointment, "APPOINTMENT_RESCHEDULED",
                "Appointment rescheduled",
                notificationService.appointmentMessage("An appointment was rescheduled to", appointment));
        waitlistService.notifyAvailableSlot(doctor.getId(), previousAvailability.getAvailableDate(),
                previousAvailability.getStartTime(), appointment);
        return toView(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentRescheduleView> patientRescheduleHistory(Long patientUserId, Long appointmentId) {
        appointmentRepository.findByIdAndPatientId(appointmentId, patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        return rescheduleRepository.findByAppointmentIdOrderByChangedAtDesc(appointmentId).stream()
                .map(history -> new AppointmentRescheduleView(history.getId(),
                        history.getPreviousAvailability().getAvailableDate(),
                        history.getPreviousAvailability().getStartTime(),
                        history.getPreviousAvailability().getEndTime(),
                        history.getNewAvailability().getAvailableDate(),
                        history.getNewAvailability().getStartTime(),
                        history.getNewAvailability().getEndTime(),
                        history.getChangedAt()))
                .toList();
    }

    @Transactional
    public AppointmentView updateByDoctor(Long doctorUserId, Long appointmentId, AppointmentStatus status) {
        Appointment appointment = appointmentRepository.findByIdAndDoctorIdForUpdate(appointmentId, doctorUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        validateTransition(appointment.getStatus(), status);
        if (status == AppointmentStatus.COMPLETED
                && LocalDateTime.of(appointment.getAvailability().getAvailableDate(),
                appointment.getAvailability().getEndTime()).isAfter(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "An appointment cannot be completed before its scheduled end");
        }
        appointment.setStatus(status);
        notificationService.notifyAppointment(appointment.getPatient().getId(), appointment,
                "APPOINTMENT_" + status.name(), "Appointment " + status.name().toLowerCase(),
                notificationService.appointmentMessage("Your appointment is", appointment));
        if (status == AppointmentStatus.CANCELLED) {
            waitlistService.notifyAvailableSlot(appointment.getDoctor().getId(),
                    appointment.getAvailability().getAvailableDate(), appointment.getAvailability().getStartTime(),
                    appointment);
        }
        return toView(appointment);
    }

    @Transactional
    public AppointmentView updateByAdmin(Long appointmentId, AppointmentStatus status) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        validateTransition(appointment.getStatus(), status);
        appointment.setStatus(status);
        notificationService.notifyAppointment(appointment.getPatient().getId(), appointment,
                "APPOINTMENT_" + status.name(), "Appointment " + status.name().toLowerCase(),
                notificationService.appointmentMessage("Your appointment is", appointment));
        if (status == AppointmentStatus.CANCELLED) {
            waitlistService.notifyAvailableSlot(appointment.getDoctor().getId(),
                    appointment.getAvailability().getAvailableDate(), appointment.getAvailability().getStartTime(),
                    appointment);
        }
        return toView(appointment);
    }

    private void validateTransition(AppointmentStatus current, AppointmentStatus next) {
        boolean valid = switch (next) {
            case CONFIRMED, REJECTED -> current == AppointmentStatus.PENDING;
            case COMPLETED -> current == AppointmentStatus.CONFIRMED;
            case CANCELLED -> current == AppointmentStatus.PENDING || current == AppointmentStatus.CONFIRMED;
            case PENDING -> false;
        };
        if (!valid) {
            throw new ApiException(HttpStatus.CONFLICT, "Appointment cannot transition from " + current + " to " + next);
        }
    }

    private AppointmentView toView(Appointment appointment) {
        var doctorUser = appointment.getDoctor().getUser();
        var patientUser = appointment.getPatient().getUser();
        var availability = appointment.getAvailability();
        return new AppointmentView(appointment.getId(), appointment.getStatus(), availability.getAvailableDate(),
                availability.getStartTime(), availability.getEndTime(), appointment.getReason(),
                appointment.getCreatedAt(), appointment.getDoctor().getId(), doctorUser.getFirstName(),
                doctorUser.getLastName(), appointment.getDoctor().getSpecialization().getName(),
                appointment.getPatient().getId(), patientUser.getFirstName(), patientUser.getLastName(),
                patientUser.getEmail());
    }
}
