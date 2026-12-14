CREATE TABLE appointment_payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT NOT NULL,
    provider_order_id VARCHAR(100) NOT NULL,
    provider_payment_id VARCHAR(100) NULL,
    amount_paise BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(16) NOT NULL,
    paid_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_appointment_payments PRIMARY KEY (id),
    CONSTRAINT uk_appointment_payment_id UNIQUE (appointment_id),
    CONSTRAINT uk_appointment_payment_order UNIQUE (provider_order_id),
    CONSTRAINT uk_appointment_payment_provider_payment UNIQUE (provider_payment_id),
    CONSTRAINT fk_appointment_payment_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
);
