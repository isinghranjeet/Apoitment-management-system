CREATE TABLE appointment_reschedule_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT NOT NULL,
    previous_availability_id BIGINT NOT NULL,
    new_availability_id BIGINT NOT NULL,
    changed_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_appointment_reschedule_history PRIMARY KEY (id),
    CONSTRAINT fk_reschedule_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id),
    CONSTRAINT fk_reschedule_previous_availability FOREIGN KEY (previous_availability_id) REFERENCES doctor_availabilities (id),
    CONSTRAINT fk_reschedule_new_availability FOREIGN KEY (new_availability_id) REFERENCES doctor_availabilities (id),
    INDEX idx_reschedule_appointment (appointment_id)
);
