--liquibase formatted sql

--changeset yowpainter:tenant-008-event-geolocation
ALTER TABLE event
    ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;
