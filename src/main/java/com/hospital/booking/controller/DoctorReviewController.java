package com.hospital.booking.controller;

import com.hospital.booking.dto.DoctorReviewSummaryView;
import com.hospital.booking.service.DoctorReviewService;
import com.hospital.booking.service.DoctorService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/doctors/{doctorId}/reviews")
public class DoctorReviewController {
    private final DoctorReviewService doctorReviewService;
    private final DoctorService doctorService;

    public DoctorReviewController(DoctorReviewService doctorReviewService, DoctorService doctorService) {
        this.doctorReviewService = doctorReviewService;
        this.doctorService = doctorService;
    }

    @GetMapping
    public DoctorReviewSummaryView reviews(@PathVariable Long doctorId) {
        doctorService.findActive(doctorId);
        return doctorReviewService.forDoctor(doctorId);
    }
}
