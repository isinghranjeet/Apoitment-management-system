package com.hospital.booking.controller;

import com.hospital.booking.dto.AvailabilityRequest;
import com.hospital.booking.dto.AvailabilityView;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.AvailabilityService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/doctor/availability")
@PreAuthorize("hasRole('DOCTOR')")
@SecurityRequirement(name = "bearerAuth")
public class AvailabilityController {
    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AvailabilityView add(@AuthenticationPrincipal AppUserPrincipal principal,
                                @Valid @RequestBody AvailabilityRequest request) {
        return availabilityService.add(principal.id(), request);
    }

    @DeleteMapping("/{availabilityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long availabilityId) {
        availabilityService.remove(principal.id(), availabilityId);
    }
}
