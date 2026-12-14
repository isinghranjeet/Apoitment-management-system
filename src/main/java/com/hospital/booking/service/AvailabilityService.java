package com.hospital.booking.service;

import com.hospital.booking.dto.AvailabilityRequest;
import com.hospital.booking.dto.AvailabilityView;
import com.hospital.booking.dto.AvailabilitySuggestionView;
import com.hospital.booking.entity.Doctor;
import com.hospital.booking.entity.DoctorAvailability;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.AppointmentRepository;
import com.hospital.booking.repository.AvailabilityRepository;
import com.hospital.booking.repository.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AvailabilityService {
    private final AvailabilityRepository availabilityRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public AvailabilityService(AvailabilityRepository availabilityRepository, DoctorRepository doctorRepository,
                               AppointmentRepository appointmentRepository) {
        this.availabilityRepository = availabilityRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public List<AvailabilityView> findOpenSlots(Long doctorId, LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Availability date must not be in the past");
        }
        return availabilityRepository.findOpenSlots(doctorId, date).stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySuggestionView> findSuggestions(LocalDate fromDate, int days, String specialization) {
        if (fromDate.isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Suggestion date must not be in the past");
        }
        if (days < 1 || days > 30) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Suggestion window must be between 1 and 30 days");
        }
        String normalizedSpecialization = specialization == null || specialization.isBlank()
                ? null : specialization.trim();
        return availabilityRepository.findOpenSuggestions(fromDate, fromDate.plusDays(days - 1),
                        normalizedSpecialization).stream()
                .limit(10)
                .map(slot -> new AvailabilitySuggestionView(slot.getId(), slot.getDoctor().getId(),
                        slot.getDoctor().getUser().getFirstName(), slot.getDoctor().getUser().getLastName(),
                        slot.getDoctor().getSpecialization().getName(), slot.getAvailableDate(),
                        slot.getStartTime(), slot.getEndTime()))
                .toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AvailabilityView add(Long userId, AvailabilityRequest request) {
        Doctor doctor = doctorRepository.findByIdForUpdate(userId)
                .filter(Doctor::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active doctor account not found"));
        validateWindow(request);
        if (availabilityRepository.hasOverlappingAvailability(doctor.getId(), request.date(),
                request.startTime(), request.endTime())) {
            throw new ApiException(HttpStatus.CONFLICT, "Availability overlaps an existing time slot");
        }
        DoctorAvailability saved = availabilityRepository.save(new DoctorAvailability(doctor, request.date(),
                request.startTime(), request.endTime()));
        return toView(saved);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void remove(Long userId, Long availabilityId) {
        doctorRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor account not found"));
        DoctorAvailability availability = availabilityRepository.findByIdAndDoctorId(availabilityId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Availability slot not found"));
        if (appointmentRepository.existsByAvailabilityId(availabilityId)) {
            throw new ApiException(HttpStatus.CONFLICT, "A slot with appointment history cannot be deleted");
        }
        availabilityRepository.delete(availability);
    }

    private void validateWindow(AvailabilityRequest request) {
        if (!request.date().isAfter(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Availability must be scheduled for a future date");
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Availability end time must be after start time");
        }
        if (!LocalDateTime.of(request.date(), request.startTime()).isAfter(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Availability must start in the future");
        }
    }

    private AvailabilityView toView(DoctorAvailability availability) {
        return new AvailabilityView(availability.getId(), availability.getDoctor().getId(),
                availability.getAvailableDate(), availability.getStartTime(), availability.getEndTime());
    }
}
