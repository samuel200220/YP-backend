--liquibase formatted sql

--changeset yowpainter:public-008-ensure-artist-geolocation
ALTER TABLE public.artist
    ADD COLUMN IF NOT EXISTS specialties TEXT,
    ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;
