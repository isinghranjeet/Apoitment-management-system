package com.hospital.booking.controller;

import com.hospital.booking.dto.JoinWaitlistRequest;
import com.hospital.booking.dto.WaitlistEntryView;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.WaitlistService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/patients/me/waitlist")
@PreAuthorize("hasRole('PATIENT')")
@SecurityRequirement(name = "bearerAuth")
public class WaitlistController {
    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @GetMapping
    public List<WaitlistEntryView> list(@AuthenticationPrincipal AppUserPrincipal principal) {
        return waitlistService.forPatient(principal.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WaitlistEntryView join(@AuthenticationPrincipal AppUserPrincipal principal,
                                  @Valid @RequestBody JoinWaitlistRequest request) {
        return waitlistService.join(principal.id(), request);
    }

    @DeleteMapping("/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long entryId) {
        waitlistService.leave(principal.id(), entryId);
    }
}
