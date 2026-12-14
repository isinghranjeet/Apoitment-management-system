package com.hospital.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "patient_medical_reports",
        indexes = @Index(name = "idx_medical_report_patient_created", columnList = "patient_id,created_at"))
@Getter
@Setter
@NoArgsConstructor
public class PatientMedicalReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(name = "stored_file_key", nullable = false, unique = true, length = 36)
    private String storedFileKey;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "content_type", nullable = false, length = 80)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public PatientMedicalReport(Patient patient, String storedFileKey, String originalFileName,
                                String contentType, long fileSize, String description) {
        this.patient = patient;
        this.storedFileKey = storedFileKey;
        this.originalFileName = originalFileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.description = description;
    }
}
