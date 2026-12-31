--liquibase formatted sql

-- =====================================================================
-- Module Knowledge (plateforme d'apprentissage / "Atelier")
-- Contenus partages par toute la plateforme : stockes dans le schema public.
-- =====================================================================

--changeset yowpainter:knowledge-001-taxonomy
CREATE TABLE IF NOT EXISTS public.knowledge_category (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parent_id     UUID REFERENCES public.knowledge_category (id) ON DELETE SET NULL,
    name          VARCHAR(120) NOT NULL,
    slug          VARCHAR(140) NOT NULL UNIQUE,
    description   TEXT,
    icon          VARCHAR(40),
    color         VARCHAR(20),
    display_order INT          NOT NULL DEFAULT 0,
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_knowledge_category_parent ON public.knowledge_category (parent_id);

CREATE TABLE IF NOT EXISTS public.knowledge_tag (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(80)  NOT NULL,
    slug       VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP    NOT NULL DEFAULT now()
);

--changeset yowpainter:knowledge-002-sheets
CREATE TABLE IF NOT EXISTS public.knowledge_sheet (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug                 VARCHAR(200) NOT NULL UNIQUE,
    title                VARCHAR(255) NOT NULL,
    question             VARCHAR(500) NOT NULL,
    summary              TEXT,
    tool                 VARCHAR(120),
    reading_time_minutes INT,
    level                VARCHAR(20)  NOT NULL,
    category_id          UUID         NOT NULL REFERENCES public.knowledge_category (id) ON DELETE RESTRICT,
    author_id            UUID         NOT NULL REFERENCES public.app_user (id) ON DELETE CASCADE,
    status               VARCHAR(20)  NOT NULL,
    rejection_reason     TEXT,
    cover_image_url      VARCHAR(1000),
    pigment_code         VARCHAR(40),
    swatch_colors        VARCHAR(255),
    view_count           BIGINT       NOT NULL DEFAULT 0,
    submitted_at         TIMESTAMP,
    published_at         TIMESTAMP,
    reviewed_at          TIMESTAMP,
    reviewed_by          UUID,
    created_at           TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at           TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_knowledge_sheet_status ON public.knowledge_sheet (status);
CREATE INDEX IF NOT EXISTS idx_knowledge_sheet_author ON public.knowledge_sheet (author_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_sheet_category ON public.knowledge_sheet (category_id);

CREATE TABLE IF NOT EXISTS public.knowledge_sheet_section (
    id       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sheet_id UUID NOT NULL REFERENCES public.knowledge_sheet (id) ON DELETE CASCADE,
    position INT  NOT NULL,
    label    VARCHAR(80),
    title    VARCHAR(255) NOT NULL,
    body     TEXT
);
CREATE INDEX IF NOT EXISTS idx_knowledge_sheet_section_sheet ON public.knowledge_sheet_section (sheet_id);

CREATE TABLE IF NOT EXISTS public.knowledge_sheet_tag (
    sheet_id UUID NOT NULL REFERENCES public.knowledge_sheet (id) ON DELETE CASCADE,
    tag_id   UUID NOT NULL REFERENCES public.knowledge_tag (id) ON DELETE CASCADE,
    PRIMARY KEY (sheet_id, tag_id)
);

CREATE TABLE IF NOT EXISTS public.knowledge_sheet_relation (
    sheet_id         UUID NOT NULL REFERENCES public.knowledge_sheet (id) ON DELETE CASCADE,
    related_sheet_id UUID NOT NULL REFERENCES public.knowledge_sheet (id) ON DELETE CASCADE,
    PRIMARY KEY (sheet_id, related_sheet_id),
    CONSTRAINT chk_knowledge_sheet_relation_self CHECK (sheet_id <> related_sheet_id)
);

CREATE TABLE IF NOT EXISTS public.knowledge_sheet_media (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sheet_id   UUID          NOT NULL REFERENCES public.knowledge_sheet (id) ON DELETE CASCADE,
    url        VARCHAR(1000) NOT NULL,
    media_type VARCHAR(10)   NOT NULL,
    caption    VARCHAR(255),
    position   INT           NOT NULL DEFAULT 0,
    created_at TIMESTAMP     NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_knowledge_sheet_media_sheet ON public.knowledge_sheet_media (sheet_id);

CREATE TABLE IF NOT EXISTS public.knowledge_technique (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(120) NOT NULL,
    slug          VARCHAR(140) NOT NULL UNIQUE,
    description   TEXT,
    icon          VARCHAR(40),
    level         VARCHAR(20)  NOT NULL,
    sheet_id      UUID REFERENCES public.knowledge_sheet (id) ON DELETE SET NULL,
    display_order INT          NOT NULL DEFAULT 0,
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP
);

--changeset yowpainter:knowledge-003-roadmaps
CREATE TABLE IF NOT EXISTS public.knowledge_roadmap (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug             VARCHAR(200) NOT NULL UNIQUE,
    title            VARCHAR(255) NOT NULL,
    summary          TEXT,
    audience         VARCHAR(120),
    duration_label   VARCHAR(60),
    level            VARCHAR(20)  NOT NULL,
    category_id      UUID REFERENCES public.knowledge_category (id) ON DELETE SET NULL,
    author_id        UUID         NOT NULL REFERENCES public.app_user (id) ON DELETE CASCADE,
    status           VARCHAR(20)  NOT NULL,
    rejection_reason TEXT,
    cover_image_url  VARCHAR(1000),
    view_count       BIGINT       NOT NULL DEFAULT 0,
    submitted_at     TIMESTAMP,
    published_at     TIMESTAMP,
    reviewed_at      TIMESTAMP,
    reviewed_by      UUID,
    created_at       TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_knowledge_roadmap_status ON public.knowledge_roadmap (status);
CREATE INDEX IF NOT EXISTS idx_knowledge_roadmap_author ON public.knowledge_roadmap (author_id);

CREATE TABLE IF NOT EXISTS public.knowledge_roadmap_step (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    roadmap_id  UUID         NOT NULL REFERENCES public.knowledge_roadmap (id) ON DELETE CASCADE,
    position    INT          NOT NULL,
    title       VARCHAR(255) NOT NULL,
    description TEXT
);
CREATE INDEX IF NOT EXISTS idx_knowledge_roadmap_step_roadmap ON public.knowledge_roadmap_step (roadmap_id);

CREATE TABLE IF NOT EXISTS public.knowledge_roadmap_step_sheet (
    step_id  UUID NOT NULL REFERENCES public.knowledge_roadmap_step (id) ON DELETE CASCADE,
    sheet_id UUID NOT NULL REFERENCES public.knowledge_sheet (id) ON DELETE CASCADE,
    position INT  NOT NULL,
    PRIMARY KEY (step_id, position)
);

--changeset yowpainter:knowledge-004-seed-taxonomy
INSERT INTO public.knowledge_category (id, parent_id, name, slug, description, icon, color, display_order) VALUES
    ('a0000000-0000-0000-0000-000000000001', NULL, 'Peinture', 'peinture', 'Huile, acrylique, aquarelle, tempera : maitrisez chaque medium avec des guides complets et des fiches pigments.', 'palette', '#9d6a3b', 1),
    ('a0000000-0000-0000-0000-000000000002', NULL, 'Dessin', 'dessin', 'Du croquis a la perspective avancee : fusain, graphite, sanguine et techniques mixtes sur papier.', 'pencil', '#4a7c59', 2),
    ('a0000000-0000-0000-0000-000000000003', NULL, 'Sculpture', 'sculpture', 'Argile, bronze, resine, pierre et matieres : modelage, taille directe et moulage.', 'shapes', '#5b3221', 3),
    ('a0000000-0000-0000-0000-000000000004', NULL, 'Gravure', 'gravure', 'Taille-douce, lithographie, serigraphie, linogravure : techniques d''impression artistique.', 'printer', '#1a3a5c', 4),
    ('a0000000-0000-0000-0000-000000000005', NULL, 'Mixed Media', 'mixed-media', 'Collage, assemblage, art numerique, installations : quand les disciplines se rencontrent.', 'layers', '#8c1a1a', 5),
    ('a0000000-0000-0000-0000-000000000011', 'a0000000-0000-0000-0000-000000000001', 'Technique', 'technique', 'Savoir-faire, methodes et procedes picturaux.', 'brush', '#9d6a3b', 1),
    ('a0000000-0000-0000-0000-000000000012', 'a0000000-0000-0000-0000-000000000001', 'Medium', 'medium', 'Liants, diluants, siccatifs et adjuvants.', 'droplet', '#9d6a3b', 2),
    ('a0000000-0000-0000-0000-000000000013', 'a0000000-0000-0000-0000-000000000001', 'Support', 'support', 'Toiles, panneaux, papiers et preparation des fonds.', 'frame', '#9d6a3b', 3),
    ('a0000000-0000-0000-0000-000000000014', 'a0000000-0000-0000-0000-000000000001', 'Pigment', 'pigment', 'Couleurs, transparence, opacite et stabilite lumineuse.', 'swatch', '#9d6a3b', 4)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO public.knowledge_technique (id, name, slug, description, icon, level, display_order) VALUES
    ('a0000000-0000-0000-0000-000000000021', 'Glacis', 'glacis', 'Couche de peinture transparente posee sur une couche seche pour modifier la teinte sans masquer les valeurs sous-jacentes.', 'palette', 'INTERMEDIATE', 1),
    ('a0000000-0000-0000-0000-000000000022', 'Imprimature', 'imprimature', 'Teinte de fond qui etablit une valeur moyenne et guide les ombres et les lumieres des l''ebauche.', 'brush', 'INTERMEDIATE', 2),
    ('a0000000-0000-0000-0000-000000000023', 'Impasto', 'impasto', 'Application de peinture en couches epaisses, creant relief et texture visibles.', 'layers', 'ADVANCED', 3),
    ('a0000000-0000-0000-0000-000000000024', 'Frottis', 'frottis', 'Couche tres mince de peinture opaque frottee sur la toile pour creer une transition douce entre deux tons.', 'pencil', 'INTERMEDIATE', 4),
    ('a0000000-0000-0000-0000-000000000025', 'Sfumato', 'sfumato', 'Technique de flou sans contours nets, popularisee par Leonard de Vinci : transition vaporeuse.', 'cloud', 'ADVANCED', 5),
    ('a0000000-0000-0000-0000-000000000026', 'Grisaille', 'grisaille', 'Peinture monochrome en nuances de gris servant de sous-couche pour etablir les valeurs avant les glacis colores.', 'square', 'INTERMEDIATE', 6),
    ('a0000000-0000-0000-0000-000000000027', 'Vernis a retoucher', 'vernis-a-retoucher', 'Vernis temporaire applique sur une couche seche pour raviver les couleurs et permettre la reprise du travail.', 'sparkles', 'BEGINNER', 7),
    ('a0000000-0000-0000-0000-000000000028', 'Preparation du support', 'preparation-du-support', 'Appretage au gesso acrylique pour uniformiser l''absorption, securiser le fond et ameliorer l''accroche.', 'frame', 'BEGINNER', 8)
ON CONFLICT (slug) DO NOTHING;
