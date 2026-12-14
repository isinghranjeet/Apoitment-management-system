package com.hospital.booking.controller;

import com.hospital.booking.dto.CreateMedicationReminderRequest;
import com.hospital.booking.dto.MedicationReminderView;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.MedicationReminderService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/patients/me/medication-reminders")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('PATIENT')")
public class MedicationReminderController {
    private final MedicationReminderService reminderService;

    public MedicationReminderController(MedicationReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    public List<MedicationReminderView> list(@AuthenticationPrincipal AppUserPrincipal principal) {
        return reminderService.list(principal.id());
    }

    @PostMapping("/prescriptions/{prescriptionId}")
    @ResponseStatus(HttpStatus.CREATED)
    public MedicationReminderView create(@AuthenticationPrincipal AppUserPrincipal principal,
                                         @PathVariable Long prescriptionId,
                                         @Valid @RequestBody CreateMedicationReminderRequest request) {
        return reminderService.create(principal.id(), prescriptionId, request);
    }

    @DeleteMapping("/{reminderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long reminderId) {
        reminderService.delete(principal.id(), reminderId);
    }
}
