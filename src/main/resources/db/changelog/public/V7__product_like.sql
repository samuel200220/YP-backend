--liquibase formatted sql

--changeset yowpainter:7
CREATE TABLE IF NOT EXISTS public.product_like (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    product_id UUID NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uk_product_like UNIQUE (user_id, product_id)
);
