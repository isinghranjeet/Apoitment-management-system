package com.hospital.booking.controller;

import com.hospital.booking.dto.SymptomCheckRequest;
import com.hospital.booking.dto.SymptomCheckResponse;
import com.hospital.booking.service.AiAssistantService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('PATIENT')")
public class AiAssistantController {
    private final AiAssistantService aiAssistantService;

    public AiAssistantController(AiAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    @PostMapping("/symptom-check")
    public SymptomCheckResponse checkSymptoms(@Valid @RequestBody SymptomCheckRequest request) {
        return aiAssistantService.checkSymptoms(request);
    }
}
