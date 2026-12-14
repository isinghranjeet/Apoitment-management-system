package com.hospital.booking.service;

import com.hospital.booking.dto.DoctorView;
import com.hospital.booking.entity.Doctor;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoctorService {
    private final DoctorRepository doctorRepository;

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Transactional(readOnly = true)
    public List<DoctorView> findAll(String specialization) {
        List<Doctor> doctors = specialization == null || specialization.isBlank()
                ? doctorRepository.findByActiveTrueOrderByUserLastNameAscUserFirstNameAsc()
                : doctorRepository.findByActiveTrueAndSpecializationNameIgnoreCaseOrderByUserLastNameAsc(specialization.trim());
        return doctors.stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public DoctorView findActive(Long id) {
        return doctorRepository.findById(id)
                .filter(Doctor::isActive)
                .map(this::toView)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor not found"));
    }

    public DoctorView toView(Doctor doctor) {
        return new DoctorView(doctor.getId(), doctor.getUser().getFirstName(), doctor.getUser().getLastName(),
                doctor.getUser().getEmail(), doctor.getSpecialization().getName(),
                doctor.getLicenseNumber(), doctor.getBio(), doctor.getYearsExperience(), doctor.isActive());
    }
}
