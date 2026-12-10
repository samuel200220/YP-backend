--liquibase formatted sql

--changeset yowpainter:public-007-blockchain-wallet
ALTER TABLE public.wallet
    ADD COLUMN IF NOT EXISTS blockchain_wallet_id UUID,
    ADD COLUMN IF NOT EXISTS blockchain_public_key VARCHAR(255),
    ADD COLUMN IF NOT EXISTS blockchain_private_key VARCHAR(255),
    ADD COLUMN IF NOT EXISTS blockchain_fingerprint VARCHAR(255);

ALTER TABLE public.wallet_transaction
    ADD COLUMN IF NOT EXISTS blockchain_tx_id UUID,
    ADD COLUMN IF NOT EXISTS blockchain_tx_hash VARCHAR(255);
