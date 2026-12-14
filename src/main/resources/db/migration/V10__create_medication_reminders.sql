CREATE TABLE medication_reminders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    prescription_id BIGINT NOT NULL,
    reminder_time TIME NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    last_sent_on DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_medication_reminders PRIMARY KEY (id),
    CONSTRAINT fk_medication_reminder_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_medication_reminder_prescription FOREIGN KEY (prescription_id) REFERENCES prescriptions (id),
    INDEX idx_medication_reminder_due (active, start_date, end_date, reminder_time),
    INDEX idx_medication_reminder_patient (patient_id)
);
