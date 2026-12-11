ALTER TABLE payments
    ADD COLUMN gateway_order_id VARCHAR(80) NULL,
    ADD COLUMN gateway_payment_id VARCHAR(80) NULL,
    ADD COLUMN gateway_signature VARCHAR(128) NULL,
    ADD COLUMN gateway_provider VARCHAR(30) NOT NULL DEFAULT 'SANDBOX';

CREATE INDEX idx_payment_gateway_order ON payments (gateway_order_id);
