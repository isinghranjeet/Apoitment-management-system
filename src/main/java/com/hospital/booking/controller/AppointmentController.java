package com.hospital.booking.controller;

import com.hospital.booking.domain.AppointmentStatus;
import com.hospital.booking.dto.AppointmentView;
import com.hospital.booking.dto.BookAppointmentRequest;
import com.hospital.booking.dto.CreateDoctorReviewRequest;
import com.hospital.booking.dto.DoctorReviewView;
import com.hospital.booking.dto.RescheduleAppointmentRequest;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.AppointmentService;
import com.hospital.booking.service.DoctorReviewService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/appointments")
@SecurityRequirement(name = "bearerAuth")
public class AppointmentController {
    private final AppointmentService appointmentService;
    private final DoctorReviewService doctorReviewService;

    public AppointmentController(AppointmentService appointmentService, DoctorReviewService doctorReviewService) {
        this.appointmentService = appointmentService;
        this.doctorReviewService = doctorReviewService;
    }

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentView book(@AuthenticationPrincipal AppUserPrincipal principal,
                                @Valid @RequestBody BookAppointmentRequest request) {
        return appointmentService.book(principal.id(), request);
    }

    @PatchMapping("/{appointmentId}/cancel")
    @PreAuthorize("hasRole('PATIENT')")
    public AppointmentView cancel(@AuthenticationPrincipal AppUserPrincipal principal,
                                  @PathVariable Long appointmentId) {
        return appointmentService.cancelByPatient(principal.id(), appointmentId);
    }

    @PutMapping("/{appointmentId}/reschedule")
    @PreAuthorize("hasRole('PATIENT')")
    public AppointmentView reschedule(@AuthenticationPrincipal AppUserPrincipal principal,
                                      @PathVariable Long appointmentId,
                                      @Valid @RequestBody RescheduleAppointmentRequest request) {
        return appointmentService.rescheduleByPatient(principal.id(), appointmentId, request);
    }

    @PostMapping("/{appointmentId}/review")
    @PreAuthorize("hasRole('PATIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorReviewView review(@AuthenticationPrincipal AppUserPrincipal principal,
                                   @PathVariable Long appointmentId,
                                   @Valid @RequestBody CreateDoctorReviewRequest request) {
        return doctorReviewService.create(principal.id(), appointmentId, request);
    }

    @GetMapping("/{appointmentId}/reschedule-history")
    @PreAuthorize("hasRole('PATIENT')")
    public List<com.hospital.booking.dto.AppointmentRescheduleView> rescheduleHistory(
            @AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long appointmentId) {
        return appointmentService.patientRescheduleHistory(principal.id(), appointmentId);
    }

    @GetMapping("/doctor")
    @PreAuthorize("hasRole('DOCTOR')")
    public List<AppointmentView> doctorAppointments(@AuthenticationPrincipal AppUserPrincipal principal) {
        return appointmentService.doctorAppointments(principal.id());
    }

    @PatchMapping("/{appointmentId}/decision")
    @PreAuthorize("hasRole('DOCTOR')")
    public AppointmentView decide(@AuthenticationPrincipal AppUserPrincipal principal,
                                  @PathVariable Long appointmentId,
                                  @RequestParam AppointmentStatus status) {
        if (status != AppointmentStatus.CONFIRMED && status != AppointmentStatus.REJECTED
                && status != AppointmentStatus.COMPLETED) {
            throw new com.hospital.booking.exception.ApiException(HttpStatus.BAD_REQUEST,
                    "Doctors may confirm, reject, or complete an appointment");
        }
        return appointmentService.updateByDoctor(principal.id(), appointmentId, status);
    }
}
