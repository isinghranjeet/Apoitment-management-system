CREATE TABLE appointment_video_consultations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT NOT NULL,
    room_name VARCHAR(80) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_appointment_video_consultations PRIMARY KEY (id),
    CONSTRAINT uk_video_consultation_appointment UNIQUE (appointment_id),
    CONSTRAINT uk_video_consultation_room UNIQUE (room_name),
    CONSTRAINT fk_video_consultation_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
);
