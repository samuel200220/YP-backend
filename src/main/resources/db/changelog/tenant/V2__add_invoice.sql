--liquibase formatted sql

--changeset yowpainter:tenant-005-invoices
CREATE TABLE IF NOT EXISTS invoice (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL UNIQUE REFERENCES shop_order (id),
    invoice_number VARCHAR(255) NOT NULL UNIQUE,
    amount NUMERIC NOT NULL,
    currency VARCHAR(255) NOT NULL DEFAULT 'XAF',
    status VARCHAR(255) NOT NULL,
    pdf_url VARCHAR(255),
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);
