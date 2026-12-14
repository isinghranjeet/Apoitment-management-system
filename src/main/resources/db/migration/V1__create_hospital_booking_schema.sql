CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    password VARCHAR(255) NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    user_role VARCHAR(16) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE patients (
    id BIGINT NOT NULL,
    date_of_birth DATE NULL,
    phone_number VARCHAR(20) NULL,
    CONSTRAINT pk_patients PRIMARY KEY (id),
    CONSTRAINT fk_patients_user FOREIGN KEY (id) REFERENCES users (id)
);

CREATE TABLE specializations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    CONSTRAINT pk_specializations PRIMARY KEY (id),
    CONSTRAINT uk_specialization_name UNIQUE (name)
);

CREATE TABLE doctors (
    id BIGINT NOT NULL,
    specialization_id BIGINT NOT NULL,
    license_number VARCHAR(80) NOT NULL,
    bio VARCHAR(2000) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_doctors PRIMARY KEY (id),
    CONSTRAINT uk_doctors_license UNIQUE (license_number),
    CONSTRAINT fk_doctors_user FOREIGN KEY (id) REFERENCES users (id),
    CONSTRAINT fk_doctors_specialization FOREIGN KEY (specialization_id) REFERENCES specializations (id),
    INDEX idx_doctor_specialization (specialization_id)
);

CREATE TABLE doctor_availabilities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    doctor_id BIGINT NOT NULL,
    available_date DATE NOT NULL,
    start_time TIME(6) NOT NULL,
    end_time TIME(6) NOT NULL,
    CONSTRAINT pk_doctor_availabilities PRIMARY KEY (id),
    CONSTRAINT uk_doctor_availability_slot UNIQUE (doctor_id, available_date, start_time, end_time),
    CONSTRAINT fk_availability_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    INDEX idx_availability_doctor_date (doctor_id, available_date)
);

CREATE TABLE appointments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    availability_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL,
    reason VARCHAR(1000) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_appointments PRIMARY KEY (id),
    CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_appointments_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    CONSTRAINT fk_appointments_availability FOREIGN KEY (availability_id) REFERENCES doctor_availabilities (id),
    INDEX idx_appointment_patient (patient_id),
    INDEX idx_appointment_doctor_slot (doctor_id, availability_id)
);
