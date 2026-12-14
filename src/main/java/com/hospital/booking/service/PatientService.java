package com.hospital.booking.service;

import com.hospital.booking.dto.PatientView;
import com.hospital.booking.dto.UpdatePatientProfileRequest;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {
    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    @Transactional(readOnly = true)
    public PatientView profile(Long userId) {
        var patient = patientRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found"));
        var user = patient.getUser();
        return new PatientView(patient.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                patient.getDateOfBirth(), patient.getPhoneNumber(), user.isEnabled());
    }

    @Transactional
    public PatientView updateProfile(Long userId, UpdatePatientProfileRequest request) {
        var patient = patientRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found"));
        var user = patient.getUser();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setPhoneNumber(request.phoneNumber() == null || request.phoneNumber().isBlank()
                ? null : request.phoneNumber().trim());
        return new PatientView(patient.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                patient.getDateOfBirth(), patient.getPhoneNumber(), user.isEnabled());
    }
}
