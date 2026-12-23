--liquibase formatted sql

--changeset yowpainter:public-010-kernel-payment-wallet
ALTER TABLE public.wallet
    ADD COLUMN IF NOT EXISTS kernel_wallet_id UUID;

ALTER TABLE public.wallet_transaction
    ADD COLUMN IF NOT EXISTS kernel_transaction_id UUID,
    ADD COLUMN IF NOT EXISTS status VARCHAR(255);

ALTER TABLE public.payment
    ADD COLUMN IF NOT EXISTS checkout_session_id UUID,
    ADD COLUMN IF NOT EXISTS failure_reason VARCHAR(512);
