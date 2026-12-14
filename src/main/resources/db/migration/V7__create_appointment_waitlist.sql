CREATE TABLE appointment_waitlist_entries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    requested_date DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL,
    notified_at TIMESTAMP(6) NULL,
    CONSTRAINT pk_appointment_waitlist_entries PRIMARY KEY (id),
    CONSTRAINT uk_waitlist_patient_doctor_date UNIQUE (patient_id, doctor_id, requested_date),
    CONSTRAINT fk_waitlist_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_waitlist_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    INDEX idx_waitlist_doctor_date_active (doctor_id, requested_date, active)
);
