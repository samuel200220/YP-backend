--liquibase formatted sql

-- =====================================================================
-- Module Knowledge, etapes 4 a 8 : questions des visiteurs, signalements,
-- journal d'audit, specialites et coordonnees des artistes.
-- =====================================================================

--changeset yowpainter:knowledge-004-questions
-- Une question est "repondue" des qu'elle pointe vers une fiche OU une roadmap.
-- ON DELETE SET NULL : si le contenu est supprime, la question redevient en attente.
CREATE TABLE IF NOT EXISTS public.knowledge_question (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    question_text VARCHAR(500) NOT NULL,
    author_name   VARCHAR(100),
    sheet_id      UUID REFERENCES public.knowledge_sheet (id) ON DELETE SET NULL,
    roadmap_id    UUID REFERENCES public.knowledge_roadmap (id) ON DELETE SET NULL,
    answered_by   UUID,
    answered_at   TIMESTAMP,
    created_at    TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT chk_knowledge_question_single_link CHECK (sheet_id IS NULL OR roadmap_id IS NULL)
);
CREATE INDEX IF NOT EXISTS idx_knowledge_question_created ON public.knowledge_question (created_at DESC);

--changeset yowpainter:knowledge-005-reports
CREATE TABLE IF NOT EXISTS public.knowledge_report (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    target_type     VARCHAR(20)  NOT NULL,
    target_id       UUID         NOT NULL,
    target_label    VARCHAR(255),
    reason          TEXT         NOT NULL,
    reporter_name   VARCHAR(100),
    status          VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    resolution_note TEXT,
    handled_by      UUID,
    handled_at      TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_knowledge_report_status ON public.knowledge_report (status, created_at DESC);

--changeset yowpainter:knowledge-006-audit-log
CREATE TABLE IF NOT EXISTS public.audit_log (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id    UUID,
    actor_email VARCHAR(255),
    action      VARCHAR(80) NOT NULL,
    target_type VARCHAR(40),
    target_id   UUID,
    details     TEXT,
    created_at  TIMESTAMP   NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_audit_log_created ON public.audit_log (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_log_action ON public.audit_log (action);

--changeset yowpainter:knowledge-007-artist-map
ALTER TABLE public.artist ADD COLUMN IF NOT EXISTS specialties TEXT;
ALTER TABLE public.artist ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION;
ALTER TABLE public.artist ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;
