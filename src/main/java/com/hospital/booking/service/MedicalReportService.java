package com.hospital.booking.service;

import com.hospital.booking.dto.MedicalReportDownload;
import com.hospital.booking.dto.MedicalReportView;
import com.hospital.booking.entity.PatientMedicalReport;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.AppointmentRepository;
import com.hospital.booking.repository.PatientMedicalReportRepository;
import com.hospital.booking.repository.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Service
public class MedicalReportService {
    private static final Logger log = LoggerFactory.getLogger(MedicalReportService.class);
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    private final PatientMedicalReportRepository reportRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final Path storageDirectory;

    public MedicalReportService(PatientMedicalReportRepository reportRepository, PatientRepository patientRepository,
                                AppointmentRepository appointmentRepository,
                                @Value("${app.medical-reports.directory:./secure-uploads}") String storageDirectory) {
        this.reportRepository = reportRepository;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    @Transactional
    public MedicalReportView upload(Long patientUserId, MultipartFile file, String description) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a medical report file to upload");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Medical report files must be 10 MB or smaller");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            log.error("Could not read uploaded medical report", exception);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the uploaded medical report");
        }
        if (content.length > MAX_FILE_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Medical report files must be 10 MB or smaller");
        }
        String extension = validatedExtension(content);
        String fileName = safeFileName(file.getOriginalFilename(), extension);
        String normalizedDescription = description == null || description.isBlank() ? null : description.trim();
        if (normalizedDescription != null && normalizedDescription.length() > 500) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Description must be 500 characters or fewer");
        }
        var patient = patientRepository.findByUserId(patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found"));
        String storedKey = UUID.randomUUID().toString();
        Path storedPath = resolveStoredPath(storedKey);
        try {
            Files.createDirectories(storageDirectory);
            Files.write(storedPath, content);
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(storedPath);
            } catch (IOException cleanupFailure) {
                exception.addSuppressed(cleanupFailure);
            }
            log.error("Could not store uploaded medical report", exception);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store the uploaded medical report");
        }

        try {
            return toView(reportRepository.saveAndFlush(new PatientMedicalReport(patient, storedKey,
                    fileName, contentType(extension), content.length, normalizedDescription)));
        } catch (RuntimeException exception) {
            deleteStoredFile(storedPath, exception);
            if (exception instanceof DataIntegrityViolationException) {
                throw new ApiException(HttpStatus.CONFLICT, "Could not save this medical report");
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<MedicalReportView> patientReports(Long patientUserId) {
        return reportRepository.findByPatientIdOrderByCreatedAtDesc(patientUserId)
                .stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<MedicalReportView> doctorReports(Long doctorUserId, Long patientId) {
        requireDoctorPatientAccess(doctorUserId, patientId);
        return reportRepository.findByPatientIdOrderByCreatedAtDesc(patientId)
                .stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public MedicalReportDownload patientDownload(Long patientUserId, Long reportId) {
        PatientMedicalReport report = reportRepository.findByIdAndPatientId(reportId, patientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Medical report not found"));
        return download(report);
    }

    @Transactional(readOnly = true)
    public MedicalReportDownload doctorDownload(Long doctorUserId, Long reportId) {
        PatientMedicalReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Medical report not found"));
        requireDoctorPatientAccess(doctorUserId, report.getPatient().getId());
        return download(report);
    }

    private void requireDoctorPatientAccess(Long doctorUserId, Long patientId) {
        if (!appointmentRepository.existsByDoctorIdAndPatientId(doctorUserId, patientId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Patient report not found");
        }
    }

    private MedicalReportDownload download(PatientMedicalReport report) {
        Path path = resolveStoredPath(report.getStoredFileKey());
        if (!Files.isRegularFile(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Medical report file not found");
        }
        return new MedicalReportDownload(new FileSystemResource(path), report.getOriginalFileName(),
                report.getContentType(), report.getFileSize());
    }

    private Path resolveStoredPath(String storedFileKey) {
        Path path = storageDirectory.resolve(storedFileKey).normalize();
        if (!path.startsWith(storageDirectory)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Medical report file not found");
        }
        return path;
    }

    private String validatedExtension(byte[] content) {
        if (content.length >= 5 && content[0] == '%' && content[1] == 'P' && content[2] == 'D'
                && content[3] == 'F' && content[4] == '-') {
            return ".pdf";
        }
        if (content.length >= 8 && (content[0] & 0xff) == 0x89 && content[1] == 'P'
                && content[2] == 'N' && content[3] == 'G' && content[4] == 0x0d
                && content[5] == 0x0a && content[6] == 0x1a && content[7] == 0x0a) {
            return ".png";
        }
        if (content.length >= 3 && (content[0] & 0xff) == 0xff && (content[1] & 0xff) == 0xd8
                && (content[2] & 0xff) == 0xff) {
            return ".jpg";
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF, PNG, and JPEG medical reports are supported");
    }

    private String safeFileName(String originalName, String extension) {
        String name = originalName == null ? "" : originalName.replace('\\', '/');
        int separator = name.lastIndexOf('/');
        if (separator >= 0) {
            name = name.substring(separator + 1);
        }
        name = name.replaceAll("[\\p{Cntrl}]", "_").trim();
        if (name.isBlank()) {
            name = "medical-report" + extension;
        } else {
            int extensionStart = name.lastIndexOf('.');
            if (extensionStart > 0) {
                name = name.substring(0, extensionStart);
            }
            name += extension;
        }
        if (name.length() > 255) {
            int extensionLength = extension.length();
            name = name.substring(name.length() - 255, name.length() - extensionLength) + extension;
        }
        return name;
    }

    private String contentType(String extension) {
        return switch (extension) {
            case ".pdf" -> "application/pdf";
            case ".png" -> "image/png";
            default -> "image/jpeg";
        };
    }

    private void deleteStoredFile(Path path, RuntimeException originalFailure) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException cleanupFailure) {
            if (originalFailure != null) {
                originalFailure.addSuppressed(cleanupFailure);
            } else {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Could not clean up an invalid medical report upload");
            }
        }
    }

    private MedicalReportView toView(PatientMedicalReport report) {
        return new MedicalReportView(report.getId(), report.getOriginalFileName(), report.getContentType(),
                report.getFileSize(), report.getDescription(), report.getCreatedAt());
    }
}
