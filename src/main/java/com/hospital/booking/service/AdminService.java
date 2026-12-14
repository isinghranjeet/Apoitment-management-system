package com.hospital.booking.service;

import com.hospital.booking.domain.Role;
import com.hospital.booking.dto.*;
import com.hospital.booking.domain.AppointmentStatus;
import com.hospital.booking.entity.Doctor;
import com.hospital.booking.entity.Patient;
import com.hospital.booking.entity.Specialization;
import com.hospital.booking.entity.User;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.DoctorRepository;
import com.hospital.booking.repository.AppointmentRepository;
import com.hospital.booking.repository.PatientRepository;
import com.hospital.booking.repository.SpecializationRepository;
import com.hospital.booking.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminService {
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final SpecializationRepository specializationRepository;
    private final PasswordEncoder passwordEncoder;
    private final DoctorService doctorService;
    private final AppointmentRepository appointmentRepository;

    public AdminService(UserRepository userRepository, PatientRepository patientRepository,
                        DoctorRepository doctorRepository, SpecializationRepository specializationRepository,
                        PasswordEncoder passwordEncoder, DoctorService doctorService,
                        AppointmentRepository appointmentRepository) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.specializationRepository = specializationRepository;
        this.passwordEncoder = passwordEncoder;
        this.doctorService = doctorService;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DoctorView> doctors() {
        return doctorRepository.findAll().stream().map(doctorService::toView).toList();
    }

    @Transactional
    public DoctorView createDoctor(CreateDoctorRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Specialization specialization = specializationRepository.findById(request.specializationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Specialization not found"));
        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.DOCTOR);
        user = userRepository.save(user);
        Doctor doctor = doctorRepository.save(new Doctor(user, specialization,
                request.licenseNumber().trim(), request.bio(), request.yearsExperience()));
        return doctorService.toView(doctor);
    }

    @Transactional
    public DoctorView updateDoctor(Long doctorId, UpdateDoctorRequest request) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor not found"));
        Specialization specialization = specializationRepository.findById(request.specializationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Specialization not found"));
        doctor.setSpecialization(specialization);
        if (request.licenseNumber() != null) {
            if (request.licenseNumber().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "License number must not be blank");
            }
            doctor.setLicenseNumber(request.licenseNumber().trim());
        }
        if (request.bio() != null) {
            doctor.setBio(request.bio());
        }
        if (request.yearsExperience() != null) {
            doctor.setYearsExperience(request.yearsExperience());
        }
        if (request.active() != null) {
            doctor.setActive(request.active());
            doctor.getUser().setEnabled(request.active());
        }
        return doctorService.toView(doctor);
    }

    @Transactional
    public void deactivateDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor not found"));
        doctor.setActive(false);
        doctor.getUser().setEnabled(false);
    }

    @Transactional(readOnly = true)
    public List<PatientView> patients() {
        return patientRepository.findAll().stream().map(this::toPatientView).toList();
    }

    @Transactional
    public void deactivatePatient(Long patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient not found"));
        patient.getUser().setEnabled(false);
    }

    @Transactional
    public PatientView setPatientActive(Long patientId, boolean active) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient not found"));
        patient.getUser().setEnabled(active);
        return toPatientView(patient);
    }

    @Transactional(readOnly = true)
    public List<SpecializationView> specializations() {
        return specializationRepository.findAll().stream()
                .map(this::toSpecializationView).toList();
    }

    @Transactional(readOnly = true)
    public AdminReportView reportSummary() {
        Map<String, Long> appointmentsByStatus = new LinkedHashMap<>();
        for (AppointmentStatus status : AppointmentStatus.values()) {
            appointmentsByStatus.put(status.name(), appointmentRepository.countByStatus(status));
        }
        List<DepartmentStatisticsView> departments = specializationRepository.findAll().stream()
                .map(specialization -> new DepartmentStatisticsView(
                        specialization.getId(),
                        specialization.getName(),
                        doctorRepository.countActiveBySpecializationId(specialization.getId()),
                        appointmentRepository.countBySpecializationId(specialization.getId())))
                .toList();
        return new AdminReportView(patientRepository.count(), doctorRepository.count(),
                doctorRepository.countByActiveTrue(), appointmentRepository.count(),
                appointmentsByStatus, departments);
    }

    @Transactional
    public SpecializationView createSpecialization(SpecializationRequest request) {
        String name = request.name().trim();
        if (specializationRepository.existsByNameIgnoreCase(name)) {
            throw new ApiException(HttpStatus.CONFLICT, "Specialization already exists");
        }
        Specialization specialization = new Specialization();
        specialization.setName(name);
        specialization.setDescription(request.description());
        return toSpecializationView(specializationRepository.save(specialization));
    }

    @Transactional
    public SpecializationView updateSpecialization(Long id, SpecializationRequest request) {
        Specialization specialization = specializationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Specialization not found"));
        String name = request.name().trim();
        specializationRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Specialization already exists");
                });
        specialization.setName(name);
        specialization.setDescription(request.description());
        return toSpecializationView(specialization);
    }

    @Transactional
    public void deleteSpecialization(Long id) {
        Specialization specialization = specializationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Specialization not found"));
        try {
            specializationRepository.delete(specialization);
            specializationRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "A specialization assigned to doctors cannot be deleted");
        }
    }

    private PatientView toPatientView(Patient patient) {
        User user = patient.getUser();
        return new PatientView(patient.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                patient.getDateOfBirth(), patient.getPhoneNumber(), user.isEnabled());
    }

    private SpecializationView toSpecializationView(Specialization specialization) {
        return new SpecializationView(specialization.getId(), specialization.getName(), specialization.getDescription());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
