--liquibase formatted sql

--changeset yowpainter:tenant-006-kernel-product-and-sales-order
ALTER TABLE product
    ADD COLUMN IF NOT EXISTS kernel_product_id UUID;

ALTER TABLE shop_order
    ADD COLUMN IF NOT EXISTS kernel_sales_order_id UUID;

--changeset yowpainter:tenant-007-kernel-payment-order
ALTER TABLE payment
    ADD COLUMN IF NOT EXISTS kernel_order_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(255),
    ADD COLUMN IF NOT EXISTS provider VARCHAR(255),
    ADD COLUMN IF NOT EXISTS method VARCHAR(255),
    ADD COLUMN IF NOT EXISTS redirect_url VARCHAR(1024),
    ADD COLUMN IF NOT EXISTS phone_number VARCHAR(255),
    ADD COLUMN IF NOT EXISTS tenant_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS invoice_id UUID;

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_idempotency_key
    ON payment (idempotency_key)
    WHERE idempotency_key IS NOT NULL;
