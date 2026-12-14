CREATE TABLE doctor_reviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    rating INT NOT NULL,
    feedback VARCHAR(1000) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_doctor_reviews PRIMARY KEY (id),
    CONSTRAINT uk_doctor_review_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_doctor_review_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id),
    CONSTRAINT fk_doctor_review_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_doctor_review_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    CONSTRAINT ck_doctor_review_rating CHECK (rating BETWEEN 1 AND 5),
    INDEX idx_doctor_review_doctor_created (doctor_id, created_at)
);
