package com.hospital.booking.controller;

import com.hospital.booking.dto.VideoConsultationView;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.VideoConsultationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/appointments")
@SecurityRequirement(name = "bearerAuth")
public class VideoConsultationController {
    private final VideoConsultationService videoConsultationService;

    public VideoConsultationController(VideoConsultationService videoConsultationService) {
        this.videoConsultationService = videoConsultationService;
    }

    @PostMapping("/{appointmentId}/video-call")
    @PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
    public VideoConsultationView createOrJoin(@AuthenticationPrincipal AppUserPrincipal principal,
                                              @PathVariable Long appointmentId) {
        return videoConsultationService.createOrJoin(principal.id(), appointmentId);
    }
}
