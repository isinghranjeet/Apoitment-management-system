package com.hospital.booking.controller;

import com.hospital.booking.dto.MedicalReportDownload;
import com.hospital.booking.dto.MedicalReportView;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.MedicalReportService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
public class MedicalReportController {
    private final MedicalReportService medicalReportService;

    public MedicalReportController(MedicalReportService medicalReportService) {
        this.medicalReportService = medicalReportService;
    }

    @PostMapping(value = "/patients/me/reports", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<MedicalReportView> uploadPatientReport(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String description) {
        return ResponseEntity.status(201).body(medicalReportService.upload(principal.id(), file, description));
    }

    @GetMapping("/patients/me/reports")
    @PreAuthorize("hasRole('PATIENT')")
    public List<MedicalReportView> patientReports(@AuthenticationPrincipal AppUserPrincipal principal) {
        return medicalReportService.patientReports(principal.id());
    }

    @GetMapping("/patients/me/reports/{reportId}/file")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<Resource> patientDownload(@AuthenticationPrincipal AppUserPrincipal principal,
                                                    @PathVariable Long reportId) {
        return asDownload(medicalReportService.patientDownload(principal.id(), reportId));
    }

    @GetMapping("/doctor/patients/{patientId}/reports")
    @PreAuthorize("hasRole('DOCTOR')")
    public List<MedicalReportView> doctorReports(@AuthenticationPrincipal AppUserPrincipal principal,
                                                 @PathVariable Long patientId) {
        return medicalReportService.doctorReports(principal.id(), patientId);
    }

    @GetMapping("/doctor/reports/{reportId}/file")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<Resource> doctorDownload(@AuthenticationPrincipal AppUserPrincipal principal,
                                                   @PathVariable Long reportId) {
        return asDownload(medicalReportService.doctorDownload(principal.id(), reportId));
    }

    private ResponseEntity<Resource> asDownload(MedicalReportDownload download) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .contentLength(download.fileSize())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(download.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(download.resource());
    }
}
