CREATE TABLE patient_medical_reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    stored_file_key VARCHAR(36) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(80) NOT NULL,
    file_size BIGINT NOT NULL,
    description VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_patient_medical_reports PRIMARY KEY (id),
    CONSTRAINT uk_patient_medical_report_file_key UNIQUE (stored_file_key),
    CONSTRAINT fk_patient_medical_report_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    INDEX idx_medical_report_patient_created (patient_id, created_at)
);
