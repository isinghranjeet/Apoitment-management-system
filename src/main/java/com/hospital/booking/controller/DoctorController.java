package com.hospital.booking.controller;

import com.hospital.booking.dto.AvailabilityView;
import com.hospital.booking.dto.AvailabilitySuggestionView;
import com.hospital.booking.dto.DoctorView;
import com.hospital.booking.dto.SpecializationView;
import com.hospital.booking.service.AdminService;
import com.hospital.booking.service.AvailabilityService;
import com.hospital.booking.service.DoctorService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class DoctorController {
    private final DoctorService doctorService;
    private final AvailabilityService availabilityService;
    private final AdminService adminService;

    public DoctorController(DoctorService doctorService, AvailabilityService availabilityService,
                            AdminService adminService) {
        this.doctorService = doctorService;
        this.availabilityService = availabilityService;
        this.adminService = adminService;
    }

    @GetMapping("/doctors")
    public List<DoctorView> doctors(@RequestParam(required = false) String specialization) {
        return doctorService.findAll(specialization);
    }

    @GetMapping("/doctors/{doctorId}")
    public DoctorView doctor(@PathVariable Long doctorId) {
        return doctorService.findActive(doctorId);
    }

    @GetMapping("/doctors/{doctorId}/availability")
    public List<AvailabilityView> slots(@PathVariable Long doctorId,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        doctorService.findActive(doctorId);
        return availabilityService.findOpenSlots(doctorId, date);
    }

    @GetMapping("/doctors/availability/suggestions")
    public List<AvailabilitySuggestionView> suggestions(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(defaultValue = "14") int days,
            @RequestParam(required = false) String specialization) {
        return availabilityService.findSuggestions(from, days, specialization);
    }

    @GetMapping("/specializations")
    public List<SpecializationView> specializations() {
        return adminService.specializations();
    }
}
