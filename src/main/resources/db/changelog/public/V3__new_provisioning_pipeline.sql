--liquibase formatted sql

--changeset yowpainter:public-009-new-provisioning-pipeline
ALTER TABLE public.app_user
    ADD COLUMN IF NOT EXISTS kernel_user_id UUID;

ALTER TABLE public.artist
    ADD COLUMN IF NOT EXISTS status VARCHAR(255),
    ADD COLUMN IF NOT EXISTS tenant_id UUID,
    ADD COLUMN IF NOT EXISTS organization_id UUID,
    ADD COLUMN IF NOT EXISTS kernel_actor_id UUID;
