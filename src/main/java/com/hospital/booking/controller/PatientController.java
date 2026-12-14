package com.hospital.booking.controller;

import com.hospital.booking.dto.AppointmentView;
import com.hospital.booking.dto.PatientView;
import com.hospital.booking.dto.UpdatePatientProfileRequest;
import com.hospital.booking.dto.PatientReviewView;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.AppointmentService;
import com.hospital.booking.service.PatientService;
import com.hospital.booking.service.DoctorReviewService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/patients")
@PreAuthorize("hasRole('PATIENT')")
@SecurityRequirement(name = "bearerAuth")
public class PatientController {
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final DoctorReviewService doctorReviewService;

    public PatientController(PatientService patientService, AppointmentService appointmentService,
                             DoctorReviewService doctorReviewService) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.doctorReviewService = doctorReviewService;
    }

    @GetMapping("/me")
    public PatientView me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return patientService.profile(principal.id());
    }

    @PatchMapping("/me")
    public PatientView updateProfile(@AuthenticationPrincipal AppUserPrincipal principal,
                                     @Valid @RequestBody UpdatePatientProfileRequest request) {
        return patientService.updateProfile(principal.id(), request);
    }

    @GetMapping("/me/appointments")
    public List<AppointmentView> appointments(@AuthenticationPrincipal AppUserPrincipal principal) {
        return appointmentService.patientHistory(principal.id());
    }

    @GetMapping("/me/reviews")
    public List<PatientReviewView> reviews(@AuthenticationPrincipal AppUserPrincipal principal) {
        return doctorReviewService.forPatient(principal.id());
    }
}
