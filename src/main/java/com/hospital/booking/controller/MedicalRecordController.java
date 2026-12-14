package com.hospital.booking.controller;

import com.hospital.booking.dto.*;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.MedicalRecordService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
public class MedicalRecordController {
    private final MedicalRecordService medicalRecordService;

    public MedicalRecordController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    @GetMapping("/patients/me/medical-records")
    @PreAuthorize("hasRole('PATIENT')")
    public List<MedicalRecordView> patientRecords(@AuthenticationPrincipal AppUserPrincipal principal) {
        return medicalRecordService.patientRecords(principal.id());
    }

    @GetMapping("/patients/me/prescriptions")
    @PreAuthorize("hasRole('PATIENT')")
    public List<PrescriptionView> patientPrescriptions(@AuthenticationPrincipal AppUserPrincipal principal) {
        return medicalRecordService.patientPrescriptions(principal.id());
    }

    @PostMapping("/doctor/appointments/{appointmentId}/medical-record")
    @PreAuthorize("hasRole('DOCTOR')")
    public MedicalRecordView createMedicalRecord(@AuthenticationPrincipal AppUserPrincipal principal,
                                                 @PathVariable Long appointmentId,
                                                 @Valid @RequestBody CreateMedicalRecordRequest request) {
        return medicalRecordService.createRecord(principal.id(), appointmentId, request);
    }

    @GetMapping("/doctor/patients/{patientId}/medical-records")
    @PreAuthorize("hasRole('DOCTOR')")
    public List<MedicalRecordView> doctorPatientRecords(@AuthenticationPrincipal AppUserPrincipal principal,
                                                        @PathVariable Long patientId) {
        return medicalRecordService.doctorPatientRecords(principal.id(), patientId);
    }

    @PostMapping("/doctor/medical-records/{recordId}/prescriptions")
    @PreAuthorize("hasRole('DOCTOR')")
    public PrescriptionView createPrescription(@AuthenticationPrincipal AppUserPrincipal principal,
                                               @PathVariable Long recordId,
                                               @Valid @RequestBody CreatePrescriptionRequest request) {
        return medicalRecordService.createPrescription(principal.id(), recordId, request);
    }
}
