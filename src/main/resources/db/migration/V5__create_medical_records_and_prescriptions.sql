CREATE TABLE medical_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    diagnosis TEXT NOT NULL,
    consultation_notes TEXT NOT NULL,
    treatment_plan TEXT NULL,
    follow_up_recommendations TEXT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_medical_records PRIMARY KEY (id),
    CONSTRAINT uk_medical_record_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_medical_record_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id),
    CONSTRAINT fk_medical_record_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_medical_record_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    INDEX idx_medical_record_patient_created (patient_id, created_at),
    INDEX idx_medical_record_doctor (doctor_id)
);

CREATE TABLE prescriptions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    medical_record_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    medicine_name VARCHAR(160) NOT NULL,
    dosage VARCHAR(120) NOT NULL,
    frequency VARCHAR(120) NOT NULL,
    duration VARCHAR(120) NOT NULL,
    instructions VARCHAR(2000) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_prescriptions PRIMARY KEY (id),
    CONSTRAINT fk_prescription_record FOREIGN KEY (medical_record_id) REFERENCES medical_records (id),
    CONSTRAINT fk_prescription_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_prescription_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    INDEX idx_prescription_patient_created (patient_id, created_at)
);
