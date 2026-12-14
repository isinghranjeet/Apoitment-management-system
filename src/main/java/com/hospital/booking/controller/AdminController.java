package com.hospital.booking.controller;

import com.hospital.booking.dto.*;
import com.hospital.booking.service.AdminService;
import com.hospital.booking.service.AppointmentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {
    private final AdminService adminService;
    private final AppointmentService appointmentService;

    public AdminController(AdminService adminService, AppointmentService appointmentService) {
        this.adminService = adminService;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/doctors")
    public List<DoctorView> doctors() {
        return adminService.doctors();
    }

    @PostMapping("/doctors")
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorView createDoctor(@Valid @RequestBody CreateDoctorRequest request) {
        return adminService.createDoctor(request);
    }

    @PutMapping("/doctors/{doctorId}")
    public DoctorView updateDoctor(@PathVariable Long doctorId, @Valid @RequestBody UpdateDoctorRequest request) {
        return adminService.updateDoctor(doctorId, request);
    }

    @DeleteMapping("/doctors/{doctorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDoctor(@PathVariable Long doctorId) {
        adminService.deactivateDoctor(doctorId);
    }

    @GetMapping("/patients")
    public List<PatientView> patients() {
        return adminService.patients();
    }

    @DeleteMapping("/patients/{patientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivatePatient(@PathVariable Long patientId) {
        adminService.deactivatePatient(patientId);
    }

    @PatchMapping("/patients/{patientId}")
    public PatientView updatePatientStatus(@PathVariable Long patientId,
                                           @Valid @RequestBody UpdatePatientStatusRequest request) {
        return adminService.setPatientActive(patientId, request.active());
    }

    @PostMapping("/specializations")
    @ResponseStatus(HttpStatus.CREATED)
    public SpecializationView createSpecialization(@Valid @RequestBody SpecializationRequest request) {
        return adminService.createSpecialization(request);
    }

    @PutMapping("/specializations/{id}")
    public SpecializationView updateSpecialization(@PathVariable Long id,
                                                   @Valid @RequestBody SpecializationRequest request) {
        return adminService.updateSpecialization(id, request);
    }

    @DeleteMapping("/specializations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSpecialization(@PathVariable Long id) {
        adminService.deleteSpecialization(id);
    }

    @GetMapping("/appointments")
    public List<AppointmentView> appointments() {
        return appointmentService.allAppointments();
    }

    @GetMapping("/reports/summary")
    public AdminReportView reportSummary() {
        return adminService.reportSummary();
    }

    @PatchMapping("/appointments/{appointmentId}")
    public AppointmentView updateAppointment(@PathVariable Long appointmentId,
                                             @Valid @RequestBody UpdateAppointmentStatusRequest request) {
        return appointmentService.updateByAdmin(appointmentId, request.status());
    }
}
