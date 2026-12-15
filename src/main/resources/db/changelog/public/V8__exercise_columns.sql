--liquibase formatted sql

--changeset yowpainter:8
ALTER TABLE public.knowledge_sheet ADD COLUMN IF NOT EXISTS exercise_json TEXT;
ALTER TABLE public.knowledge_roadmap ADD COLUMN IF NOT EXISTS exercise_json TEXT;
