--liquibase formatted sql

--changeset yowpainter:6
ALTER TABLE public.knowledge_question ADD COLUMN IF NOT EXISTS answer_text VARCHAR(2000);
