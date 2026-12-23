--liquibase formatted sql

--changeset yowpainter:tenant-009-payment-order-tracking
ALTER TABLE payment
    ADD COLUMN IF NOT EXISTS checkout_session_id UUID,
    ADD COLUMN IF NOT EXISTS failure_reason VARCHAR(512);
