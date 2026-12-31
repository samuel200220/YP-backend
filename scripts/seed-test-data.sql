-- Test/development fixtures reconstructed from the Atelier frontend mock data
-- removed in merge 7fba343. Do not execute against production.
-- Fixture accounts are profile data only; authentication remains Kernel-managed.
-- Explicit IDs and counters support local tables created by Hibernate without SQL defaults.
BEGIN;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000001'::uuid, 'claire-lescure@yowpainter.test', '{KERNEL_MANAGED}', 'Claire', 'Lescure', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (email) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ((SELECT id FROM public.app_user WHERE email = 'claire-lescure@yowpainter.test'), 'claire.lescure', 'Claire Lescure', 'Lyon', 'ACTIVE', 'Huile,Portrait')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000002'::uuid, 'marc-renaud@yowpainter.test', '{KERNEL_MANAGED}', 'Marc', 'Renaud', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000002'::uuid, 'marc.renaud', 'Marc Renaud', 'Paris', 'ACTIVE', 'Aquarelle,Paysage')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000003'::uuid, 'sophie-dumas@yowpainter.test', '{KERNEL_MANAGED}', 'Sophie', 'Dumas', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000003'::uuid, 'sophie.dumas', 'Sophie Dumas', 'Bordeaux', 'ACTIVE', 'Acrylique,Abstrait')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000004'::uuid, 'jean-marc-olivier@yowpainter.test', '{KERNEL_MANAGED}', 'Jean-Marc', 'Olivier', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000004'::uuid, 'jean-marc.olivier', 'Jean-Marc Olivier', 'Marseille', 'ACTIVE', 'Fresque,Encaustique')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000005'::uuid, 'aurelie-bonnet@yowpainter.test', '{KERNEL_MANAGED}', 'Aurélie', 'Bonnet', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000005'::uuid, 'aurelie.bonnet', 'Aurélie Bonnet', 'Nantes', 'ACTIVE', 'Dessin,Graphite')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000006'::uuid, 'pierre-lavigne@yowpainter.test', '{KERNEL_MANAGED}', 'Pierre', 'Lavigne', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000006'::uuid, 'pierre.lavigne', 'Pierre Lavigne', 'Strasbourg', 'ACTIVE', 'Huile,Nature morte')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000007'::uuid, 'marie-helene-vu@yowpainter.test', '{KERNEL_MANAGED}', 'Marie-Hélène', 'Vu', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000007'::uuid, 'marie-helene.vu', 'Marie-Hélène Vu', 'Paris', 'ACTIVE', 'Aquarelle,Botaniques')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000008'::uuid, 'guillaume-ferrand@yowpainter.test', '{KERNEL_MANAGED}', 'Guillaume', 'Ferrand', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000008'::uuid, 'guillaume.ferrand', 'Guillaume Ferrand', 'Toulouse', 'ACTIVE', 'Sculpture,Modelage')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000009'::uuid, 'nathalie-perrin@yowpainter.test', '{KERNEL_MANAGED}', 'Nathalie', 'Perrin', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000009'::uuid, 'nathalie.perrin', 'Nathalie Perrin', 'Grenoble', 'ACTIVE', 'Couleur,Pigments')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000010'::uuid, 'thomas-collet@yowpainter.test', '{KERNEL_MANAGED}', 'Thomas', 'Collet', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000010'::uuid, 'thomas.collet', 'Thomas Collet', 'Lille', 'ACTIVE', 'Gravure,Linogravure')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000011'::uuid, 'elise-pontier@yowpainter.test', '{KERNEL_MANAGED}', 'Élise', 'Pontier', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000011'::uuid, 'elise.pontier', 'Élise Pontier', 'Nice', 'ACTIVE', 'Pastel,Paysage')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000012'::uuid, 'raphael-bouvier@yowpainter.test', '{KERNEL_MANAGED}', 'Raphaël', 'Bouvier', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000012'::uuid, 'raphael.bouvier', 'Raphaël Bouvier', 'Montpellier', 'ACTIVE', 'Tempera,Icônes')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000013'::uuid, 'lucie-saunier@yowpainter.test', '{KERNEL_MANAGED}', 'Lucie', 'Saunier', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000013'::uuid, 'lucie.saunier', 'Lucie Saunier', 'Rennes', 'ACTIVE', 'Gouache,Illustration')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000014'::uuid, 'hugo-desjardins@yowpainter.test', '{KERNEL_MANAGED}', 'Hugo', 'Desjardins', '', 'ROLE_ARTIST', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;
INSERT INTO public.artist (id, slug, artist_name, location, status, specialties)
VALUES ('f0000000-0000-4000-8000-000000000014'::uuid, 'hugo.desjardins', 'Hugo Desjardins', 'Québec', 'ACTIVE', 'Huile,Marine')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, artist_name = EXCLUDED.artist_name, location = EXCLUDED.location, status = EXCLUDED.status, specialties = EXCLUDED.specialties;

INSERT INTO public.app_user (id, email, password_hash, first_name, last_name, bio, role, created_at)
VALUES ('f0000000-0000-4000-8000-000000000015'::uuid, 'admin@yowpainter.test', '{KERNEL_MANAGED}', 'Super', 'Admin', 'Administrateur de la plateforme ArtPlastique.', 'ROLE_ADMIN', '2025-05-01 09:00:00'::timestamp)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, bio = EXCLUDED.bio, role = EXCLUDED.role;

INSERT INTO public.knowledge_category (id, parent_id, name, slug, description, icon, color, display_order)
VALUES ('a0000000-0000-0000-0000-000000000015'::uuid, (SELECT id FROM public.knowledge_category WHERE slug = 'peinture'), 'Sécurité', 'securite', 'Pratiques sûres et prévention des risques en atelier.', 'shield', '#6a5a45', 5)
ON CONFLICT (slug) DO UPDATE SET name = EXCLUDED.name, parent_id = EXCLUDED.parent_id, description = EXCLUDED.description, icon = EXCLUDED.icon, color = EXCLUDED.color, display_order = EXCLUDED.display_order;
INSERT INTO public.knowledge_category (id, parent_id, name, slug, description, icon, color, display_order)
VALUES ('a0000000-0000-0000-0000-000000000016'::uuid, (SELECT id FROM public.knowledge_category WHERE slug = 'peinture'), 'Outil', 'outil', 'Outils et matériel du peintre.', 'brush', '#6a5a45', 6)
ON CONFLICT (slug) DO UPDATE SET name = EXCLUDED.name, parent_id = EXCLUDED.parent_id, description = EXCLUDED.description, icon = EXCLUDED.icon, color = EXCLUDED.color, display_order = EXCLUDED.display_order;

INSERT INTO public.knowledge_tag (id, name, slug) VALUES
  (md5('yowpainter-demo-tag:transparence')::uuid, 'transparence', 'transparence'),
  (md5('yowpainter-demo-tag:huile')::uuid, 'huile', 'huile'),
  (md5('yowpainter-demo-tag:couches')::uuid, 'couches', 'couches'),
  (md5('yowpainter-demo-tag:profondeur')::uuid, 'profondeur', 'profondeur'),
  (md5('yowpainter-demo-tag:medium')::uuid, 'médium', 'medium'),
  (md5('yowpainter-demo-tag:van-eyck')::uuid, 'Van Eyck', 'van-eyck'),
  (md5('yowpainter-demo-tag:rembrandt')::uuid, 'Rembrandt', 'rembrandt'),
  (md5('yowpainter-demo-tag:superposition')::uuid, 'superposition', 'superposition'),
  (md5('yowpainter-demo-tag:texture')::uuid, 'texture', 'texture'),
  (md5('yowpainter-demo-tag:relief')::uuid, 'relief', 'relief'),
  (md5('yowpainter-demo-tag:acrylique')::uuid, 'acrylique', 'acrylique'),
  (md5('yowpainter-demo-tag:matiere')::uuid, 'matière', 'matiere'),
  (md5('yowpainter-demo-tag:van-gogh')::uuid, 'Van Gogh', 'van-gogh'),
  (md5('yowpainter-demo-tag:couteau')::uuid, 'couteau', 'couteau'),
  (md5('yowpainter-demo-tag:flou')::uuid, 'flou', 'flou'),
  (md5('yowpainter-demo-tag:degrade')::uuid, 'dégradé', 'degrade'),
  (md5('yowpainter-demo-tag:portrait')::uuid, 'portrait', 'portrait'),
  (md5('yowpainter-demo-tag:leonard')::uuid, 'Léonard', 'leonard'),
  (md5('yowpainter-demo-tag:renaissance')::uuid, 'Renaissance', 'renaissance'),
  (md5('yowpainter-demo-tag:estompage')::uuid, 'estompage', 'estompage'),
  (md5('yowpainter-demo-tag:monochrome')::uuid, 'monochrome', 'monochrome'),
  (md5('yowpainter-demo-tag:gris')::uuid, 'gris', 'gris'),
  (md5('yowpainter-demo-tag:sous-couche')::uuid, 'sous-couche', 'sous-couche'),
  (md5('yowpainter-demo-tag:valeurs')::uuid, 'valeurs', 'valeurs'),
  (md5('yowpainter-demo-tag:preparation')::uuid, 'préparation', 'preparation'),
  (md5('yowpainter-demo-tag:glacis')::uuid, 'glacis', 'glacis'),
  (md5('yowpainter-demo-tag:direct')::uuid, 'direct', 'direct'),
  (md5('yowpainter-demo-tag:frais')::uuid, 'frais', 'frais'),
  (md5('yowpainter-demo-tag:rapide')::uuid, 'rapide', 'rapide'),
  (md5('yowpainter-demo-tag:expression')::uuid, 'expression', 'expression'),
  (md5('yowpainter-demo-tag:impressionnisme')::uuid, 'Impressionnisme', 'impressionnisme'),
  (md5('yowpainter-demo-tag:spontaneite')::uuid, 'spontanéité', 'spontaneite'),
  (md5('yowpainter-demo-tag:mince')::uuid, 'mince', 'mince'),
  (md5('yowpainter-demo-tag:transition')::uuid, 'transition', 'transition'),
  (md5('yowpainter-demo-tag:unifier')::uuid, 'unifier', 'unifier'),
  (md5('yowpainter-demo-tag:fond')::uuid, 'fond', 'fond'),
  (md5('yowpainter-demo-tag:ciel')::uuid, 'ciel', 'ciel'),
  (md5('yowpainter-demo-tag:volume')::uuid, 'volume', 'volume'),
  (md5('yowpainter-demo-tag:aquarelle')::uuid, 'aquarelle', 'aquarelle'),
  (md5('yowpainter-demo-tag:encre')::uuid, 'encre', 'encre'),
  (md5('yowpainter-demo-tag:dilution')::uuid, 'dilution', 'dilution'),
  (md5('yowpainter-demo-tag:opacite')::uuid, 'opacité', 'opacite'),
  (md5('yowpainter-demo-tag:rehaut')::uuid, 'rehaut', 'rehaut'),
  (md5('yowpainter-demo-tag:melange')::uuid, 'mélange', 'melange'),
  (md5('yowpainter-demo-tag:couvrant')::uuid, 'couvrant', 'couvrant'),
  (md5('yowpainter-demo-tag:base')::uuid, 'base', 'base'),
  (md5('yowpainter-demo-tag:bleu')::uuid, 'bleu', 'bleu'),
  (md5('yowpainter-demo-tag:semi-transparent')::uuid, 'semi-transparent', 'semi-transparent'),
  (md5('yowpainter-demo-tag:froid')::uuid, 'froid', 'froid'),
  (md5('yowpainter-demo-tag:synthetique')::uuid, 'synthétique', 'synthetique'),
  (md5('yowpainter-demo-tag:berlin')::uuid, 'Berlin', 'berlin'),
  (md5('yowpainter-demo-tag:hokusai')::uuid, 'Hokusai', 'hokusai'),
  (md5('yowpainter-demo-tag:picasso')::uuid, 'Picasso', 'picasso'),
  (md5('yowpainter-demo-tag:jaune')::uuid, 'jaune', 'jaune'),
  (md5('yowpainter-demo-tag:opaque')::uuid, 'opaque', 'opaque'),
  (md5('yowpainter-demo-tag:chair')::uuid, 'chair', 'chair'),
  (md5('yowpainter-demo-tag:chaud')::uuid, 'chaud', 'chaud'),
  (md5('yowpainter-demo-tag:paysage')::uuid, 'paysage', 'paysage'),
  (md5('yowpainter-demo-tag:terre')::uuid, 'terre', 'terre'),
  (md5('yowpainter-demo-tag:brun')::uuid, 'brun', 'brun'),
  (md5('yowpainter-demo-tag:naturel')::uuid, 'naturel', 'naturel'),
  (md5('yowpainter-demo-tag:rouge')::uuid, 'rouge', 'rouge'),
  (md5('yowpainter-demo-tag:transparent')::uuid, 'transparent', 'transparent'),
  (md5('yowpainter-demo-tag:intense')::uuid, 'intense', 'intense'),
  (md5('yowpainter-demo-tag:violet')::uuid, 'violet', 'violet'),
  (md5('yowpainter-demo-tag:vert')::uuid, 'vert', 'vert'),
  (md5('yowpainter-demo-tag:vegetation')::uuid, 'végétation', 'vegetation'),
  (md5('yowpainter-demo-tag:lumineux')::uuid, 'lumineux', 'lumineux'),
  (md5('yowpainter-demo-tag:ocre')::uuid, 'ocre', 'ocre'),
  (md5('yowpainter-demo-tag:ancien')::uuid, 'ancien', 'ancien'),
  (md5('yowpainter-demo-tag:polyvalent')::uuid, 'polyvalent', 'polyvalent'),
  (md5('yowpainter-demo-tag:liant')::uuid, 'liant', 'liant'),
  (md5('yowpainter-demo-tag:sechage')::uuid, 'séchage', 'sechage'),
  (md5('yowpainter-demo-tag:fluidite')::uuid, 'fluidité', 'fluidite'),
  (md5('yowpainter-demo-tag:solvant')::uuid, 'solvant', 'solvant'),
  (md5('yowpainter-demo-tag:nettoyage')::uuid, 'nettoyage', 'nettoyage'),
  (md5('yowpainter-demo-tag:maigre')::uuid, 'maigre', 'maigre'),
  (md5('yowpainter-demo-tag:fluide')::uuid, 'fluide', 'fluide'),
  (md5('yowpainter-demo-tag:resine')::uuid, 'résine', 'resine'),
  (md5('yowpainter-demo-tag:vernis')::uuid, 'vernis', 'vernis'),
  (md5('yowpainter-demo-tag:protection')::uuid, 'protection', 'protection'),
  (md5('yowpainter-demo-tag:finition')::uuid, 'finition', 'finition'),
  (md5('yowpainter-demo-tag:brillance')::uuid, 'brillance', 'brillance'),
  (md5('yowpainter-demo-tag:uv')::uuid, 'UV', 'uv'),
  (md5('yowpainter-demo-tag:appret')::uuid, 'apprêt', 'appret'),
  (md5('yowpainter-demo-tag:toile')::uuid, 'toile', 'toile'),
  (md5('yowpainter-demo-tag:blanc')::uuid, 'blanc', 'blanc'),
  (md5('yowpainter-demo-tag:valeur')::uuid, 'valeur', 'valeur'),
  (md5('yowpainter-demo-tag:croquis')::uuid, 'croquis', 'croquis'),
  (md5('yowpainter-demo-tag:ebauche')::uuid, 'ébauche', 'ebauche'),
  (md5('yowpainter-demo-tag:ton')::uuid, 'ton', 'ton'),
  (md5('yowpainter-demo-tag:lin')::uuid, 'lin', 'lin'),
  (md5('yowpainter-demo-tag:coton')::uuid, 'coton', 'coton'),
  (md5('yowpainter-demo-tag:support')::uuid, 'support', 'support'),
  (md5('yowpainter-demo-tag:textile')::uuid, 'textile', 'textile'),
  (md5('yowpainter-demo-tag:papier')::uuid, 'papier', 'papier'),
  (md5('yowpainter-demo-tag:grain')::uuid, 'grain', 'grain'),
  (md5('yowpainter-demo-tag:grammage')::uuid, 'grammage', 'grammage'),
  (md5('yowpainter-demo-tag:eau')::uuid, 'eau', 'eau'),
  (md5('yowpainter-demo-tag:toxicite')::uuid, 'toxicité', 'toxicite'),
  (md5('yowpainter-demo-tag:securite')::uuid, 'sécurité', 'securite'),
  (md5('yowpainter-demo-tag:plomb')::uuid, 'plomb', 'plomb'),
  (md5('yowpainter-demo-tag:cadmium')::uuid, 'cadmium', 'cadmium'),
  (md5('yowpainter-demo-tag:ventilation')::uuid, 'ventilation', 'ventilation'),
  (md5('yowpainter-demo-tag:atelier')::uuid, 'atelier', 'atelier'),
  (md5('yowpainter-demo-tag:air')::uuid, 'air', 'air'),
  (md5('yowpainter-demo-tag:sante')::uuid, 'santé', 'sante'),
  (md5('yowpainter-demo-tag:pinceau')::uuid, 'pinceau', 'pinceau'),
  (md5('yowpainter-demo-tag:outil')::uuid, 'outil', 'outil'),
  (md5('yowpainter-demo-tag:poil')::uuid, 'poil', 'poil'),
  (md5('yowpainter-demo-tag:forme')::uuid, 'forme', 'forme'),
  (md5('yowpainter-demo-tag:entretien')::uuid, 'entretien', 'entretien'),
  (md5('yowpainter-demo-tag:impasto')::uuid, 'impasto', 'impasto'),
  (md5('yowpainter-demo-tag:empatement')::uuid, 'empâtement', 'empatement'),
  (md5('yowpainter-demo-tag:brouillon')::uuid, 'brouillon', 'brouillon'),
  (md5('yowpainter-demo-tag:test')::uuid, 'test', 'test')
ON CONFLICT (slug) DO UPDATE SET name = EXCLUDED.name;

INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000001'::uuid, 'glacis', 'Le glacis', 'Qu''est-ce que le glacis et comment le maîtriser ?', 'Technique fondamentale de superposition de couches transparentes. Le glacis est l''une des plus importantes techniques de la peinture à l''huile, utilisée par les plus grands maîtres depuis le XVe siècle pour obtenir une profondeur et une luminosité inégalées.', 'Peinture à l''huile', 35, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'REVIEW', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, '2025-05-01 09:00:00.000'::timestamp, NULL)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000002'::uuid, 'impasto', 'L''impasto', 'Qu''est-ce que l''impasto et comment le maîtriser ?', 'Technique de peinture en relief où la matière est appliquée en couches épaisses. L''impasto donne une présence physique à la peinture — les coups de brosse et de couteau deviennent des éléments sculpturaux.', 'Peinture à l''huile / Acrylique', 30, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000003'::uuid, 'sfumato', 'Le sfumato', 'Qu''est-ce que le sfumato et comment le pratiquer ?', 'L''art du flou léonardien. Le sfumato est l''une des techniques les plus subtiles de l''histoire de la peinture — estomper les contours jusqu''à les faire disparaître dans une brume douce.', 'Peinture à l''huile', 28, 'ADVANCED', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000004'::uuid, 'grisaille', 'La grisaille', 'Comment peindre une grisaille et pourquoi l''utiliser ?', 'Art du monochrome préparatoire. La grisaille est la fondation invisible des plus grands chefs-d''œuvre — une peinture en nuances de gris qui sert de squelette aux glacis colorés.', 'Tous médiums', 25, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000005'::uuid, 'alla-prima', 'Peinture alla prima', 'Comment peindre alla prima et réussir un tableau en une séance ?', 'L''art de la peinture directe. L''alla prima est l''approche la plus spontanée de la peinture — tout le tableau est réalisé en une seule session, les couleurs se mélangeant directement sur la toile.', 'Peinture à l''huile', 22, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000006'::uuid, 'frottis', 'Le frottis', 'Qu''est-ce que le frottis en peinture ?', 'Couche très mince de peinture opaque frottée sur la toile pour créer une transition douce entre deux tons.', 'Peinture à l''huile', 8, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000007'::uuid, 'degrade', 'Le dégradé', 'Comment réussir un dégradé parfait ?', 'Transition progressive entre deux couleurs ou deux valeurs — fondamentale pour les ciels, les fonds et les volumes.', 'Tous médiums', 10, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000008'::uuid, 'lavis', 'Le lavis', 'Qu''est-ce que la technique du lavis ?', 'Technique consistant à appliquer une couche diluée et uniforme de couleur sur le papier, typique de l''aquarelle.', 'Aquarelle / Encre', 9, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000009'::uuid, 'blanc-titane', 'Blanc de titane', 'Pourquoi utiliser le blanc de titane ?', 'Blanc couvrant à forte opacité, le plus utilisé des blancs modernes. Idéal pour les rehauts et les mélanges opaques.', 'Acrylique / Huile', 10, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'pigment'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, 'PW6', '#f7f4ef,#f0ebe4,#e5ddd1,#d8cbb7,#c2b29b', '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000010'::uuid, 'bleu-de-prusse', 'Bleu de Prusse', 'Qu''est-ce que le Bleu de Prusse et pourquoi est-il si important ?', 'Le plus célèbre des bleus synthétiques. Découvert par accident en 1704, le Bleu de Prusse a révolutionné l''histoire de l''art en rendant le bleu accessible à tous les peintres.', 'Tous médiums', 32, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'pigment'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, 'PB27', '#0a1f35,#1a3a5c,#2a5580,#3d729e,#5a90b8', '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000011'::uuid, 'jaune-naples', 'Jaune de Naples', 'À quoi sert le Jaune de Naples ?', 'Jaune chaud et opaque, indispensable pour les carnations délicates et les paysages méditerranéens.', 'Peinture à l''huile', 12, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'pigment'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, 'PY41', '#f4e8c1,#edd99a,#e0c472,#d4a847,#c29235', '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000012'::uuid, 'terre-sienne', 'Terre de Sienne', 'Comment utiliser la Terre de Sienne ?', 'Pigment naturel brun-rouge chaud, tiré de l''argile toscane. Semi-transparent, idéal pour les glacis chauds et les ombres.', 'Tous médiums', 11, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'pigment'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, 'PBr7', '#8c5a35,#a0683d,#b07848,#c48a55,#d6a068', '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000013'::uuid, 'alizarine', 'Alizarine cramoisie', 'Qu''est-ce que l''Alizarine cramoisie ?', 'Rouge profond et transparent, idéal pour les glacis rouges intenses et les mélanges violets.', 'Tous médiums', 12, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'pigment'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, 'PR83', '#8c1a2a,#a82835,#c44048,#d65a5e,#e87878', '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000014'::uuid, 'vert-emeraude', 'Vert émeraude', 'Comment utiliser le Vert émeraude ?', 'Vert vif, transparent et lumineux. Excellent pour les paysages et les glacis de végétation.', 'Tous médiums', 10, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'pigment'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, 'PG18', '#1a4a2a,#2a6644,#3d8258,#55a070,#72b888', '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000015'::uuid, 'ocre-jaune', 'Ocre jaune', 'À quoi sert l''Ocre jaune ?', 'Pigment naturel jaune-brun, utilisé depuis la Préhistoire. Opaque et économique, base de nombreuses palettes.', 'Tous médiums', 9, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'pigment'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, 'PY43', '#d4b870,#c8a855,#ba983d,#a88828,#947818', '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000016'::uuid, 'outremer', 'Bleu outremer', 'Qu''est-ce que le Bleu outremer ?', 'Bleu profond légèrement violacé, synthétisé au XIXe siècle. Plus chaud que le Bleu de Prusse, le bleu le plus polyvalent.', 'Tous médiums', 13, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'pigment'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, 'PB29', '#1a2860,#2a3d80,#3d55a0,#5570bb,#7288d0', '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000017'::uuid, 'huile-de-lin', 'Huile de lin', 'À quoi sert l''huile de lin en peinture ?', 'Base du liant classique pour enrichir la pâte, ralentir le séchage et réaliser des glacis transparents.', 'Peinture à l''huile', 15, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'medium'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000018'::uuid, 'essence-terebenthine', 'Essence de térébenthine', 'Comment utiliser l''essence de térébenthine ?', 'Solvant traditionnel pour diluer la peinture à l''huile, nettoyer les pinceaux et préparer les couches maigres.', 'Peinture à l''huile', 10, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'medium'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000019'::uuid, 'medium-a-peindre', 'Médium à peindre', 'Qu''est-ce qu''un médium à peindre ?', 'Mélange prêt à l''emploi d''huile, de résine et de solvant. Améliore la fluidité, la transparence et la solidité.', 'Peinture à l''huile', 12, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'medium'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000020'::uuid, 'vernis-final', 'Vernis final', 'Comment vernir un tableau terminé ?', 'Couche protectrice appliquée sur tableau sec. Protège des UV, de la poussière et unifie la brillance.', 'Peinture à l''huile', 14, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'medium'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000021'::uuid, 'gesso-acrylique', 'Gesso acrylique', 'Comment préparer une toile avec du gesso ?', 'Sous-couche blanche pour uniformiser l''absorption et améliorer l''accroche sur toile, bois ou papier.', 'Préparation de toile', 20, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'support'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000022'::uuid, 'imprimature', 'Imprimature', 'Qu''est-ce qu''une imprimature ?', 'Teinte de fond colorée posée sur le gesso. Établit une valeur moyenne guidant les ombres et lumières.', 'Ébauche', 25, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'support'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000023'::uuid, 'toile-lin-vs-coton', 'Toile : lin vs coton', 'Quelle toile choisir : lin ou coton ?', 'Comparaison des deux principaux supports textiles : résistance, texture, prix et durabilité.', 'Choix du support', 9, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'support'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000024'::uuid, 'papier-aquarelle', 'Papier aquarelle', 'Comment choisir son papier aquarelle ?', 'Guide de choix : grammage, grain et composition pour maîtriser l''eau et la diffusion des pigments.', 'Aquarelle', 10, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'support'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000025'::uuid, 'toxicite-pigments', 'Toxicité des pigments', 'Quels pigments sont toxiques et comment s''en protéger ?', 'Guide des pigments toxiques (plomb, cadmium, cobalt) et mesures de protection indispensables en atelier.', 'Atelier', 16, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'securite'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000026'::uuid, 'ventilation-atelier', 'Ventilation de l''atelier', 'Comment bien ventiler son atelier de peinture ?', 'Conseils pour évacuer les solvants, renouveler l''air et protéger sa santé respiratoire.', 'Atelier', 8, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'securite'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000027'::uuid, 'pinceaux', 'Les pinceaux', 'Comment choisir ses pinceaux de peinture ?', 'Guide complet des formes, tailles et types de poils : plat, rond, usé bombé, éventail et spalter.', 'Tous médiums', 14, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'outil'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000028'::uuid, 'couteau-a-peindre', 'Le couteau à peindre', 'Comment utiliser un couteau à peindre ?', 'Outil en acier flexible pour appliquer la peinture en épaisseur, créer des textures et gratter la surface.', 'Peinture à l''huile / Acrylique', 8, 'INTERMEDIATE', (SELECT id FROM public.knowledge_category WHERE slug = 'outil'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, NULL, NULL, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, category_id, author_id, status, view_count, pigment_code, swatch_colors, created_at, updated_at, submitted_at, published_at)
VALUES ('b0000000-0000-4000-8000-000000000029'::uuid, 'essai-pigment-local', 'Essai pigment local', 'Comment tester un pigment inconnu ?', 'Brouillon personnel pour structurer un protocole de test rapide en atelier.', 'Atelier', 8, 'BEGINNER', (SELECT id FROM public.knowledge_category WHERE slug = 'technique'), 'f0000000-0000-4000-8000-000000000007'::uuid, 'DRAFT', 0, NULL, NULL, '2025-06-05 14:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, NULL)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, question = EXCLUDED.question, summary = EXCLUDED.summary, tool = EXCLUDED.tool, reading_time_minutes = EXCLUDED.reading_time_minutes, level = EXCLUDED.level, category_id = EXCLUDED.category_id, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, pigment_code = EXCLUDED.pigment_code, swatch_colors = EXCLUDED.swatch_colors, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
DELETE FROM public.knowledge_sheet_section WHERE sheet_id IN (SELECT id FROM public.knowledge_sheet WHERE slug IN ('glacis', 'impasto', 'sfumato', 'grisaille', 'alla-prima', 'frottis', 'degrade', 'lavis', 'blanc-titane', 'bleu-de-prusse', 'jaune-naples', 'terre-sienne', 'alizarine', 'vert-emeraude', 'ocre-jaune', 'outremer', 'huile-de-lin', 'essence-terebenthine', 'medium-a-peindre', 'vernis-final', 'gesso-acrylique', 'imprimature', 'toile-lin-vs-coton', 'papier-aquarelle', 'toxicite-pigments', 'ventilation-atelier', 'pinceaux', 'couteau-a-peindre', 'essai-pigment-local'));
DELETE FROM public.knowledge_sheet_tag WHERE sheet_id IN (SELECT id FROM public.knowledge_sheet WHERE slug IN ('glacis', 'impasto', 'sfumato', 'grisaille', 'alla-prima', 'frottis', 'degrade', 'lavis', 'blanc-titane', 'bleu-de-prusse', 'jaune-naples', 'terre-sienne', 'alizarine', 'vert-emeraude', 'ocre-jaune', 'outremer', 'huile-de-lin', 'essence-terebenthine', 'medium-a-peindre', 'vernis-final', 'gesso-acrylique', 'imprimature', 'toile-lin-vs-coton', 'papier-aquarelle', 'toxicite-pigments', 'ventilation-atelier', 'pinceaux', 'couteau-a-peindre', 'essai-pigment-local'));

INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:0')::uuid, id, 0, 'Définition', 'Principe optique du glacis', 'Un glacis est une couche de peinture très diluée, posée sur une couche déjà parfaitement sèche. Contrairement à une couche opaque qui masque ce qui se trouve en dessous, le glacis agit comme un filtre coloré translucide. La lumière traverse la couche supérieure, rebondit sur la couche inférieure et remonte vers l''œil du spectateur — c''est ce double trajet lumineux qui confère au glacis sa profondeur caractéristique.

Physiquement, ce phénomène est comparable à celui d''un vitrail : la lumière est partiellement absorbée et partiellement réfléchie à chaque interface air/peinture et peinture/sous-couche. Le résultat est une couleur composite que l''on ne peut pas obtenir par simple mélange sur palette. Un rouge glacé sur un bleu ne donne pas du violet, mais un rouge profond vibrant que seul l''œil peut percevoir dans toute sa complexité.

Cette technique exploite le principe de la synthèse soustractive : chaque couche de glacis absorbe certaines longueurs d''onde et en transmet d''autres. En superposant des glacis de couleurs différentes, on peut créer des teintes d''une richesse inouïe — c''est ce qui explique la luminosité quasi surnaturelle des portraits de Van Eyck ou des natures mortes de Chardin.

La différence fondamentale avec une couche opaque réside dans le fait que le glacis laisse lire la valeur et la texture sous-jacentes. C''est un outil de nuance et de modulation, pas de couverture. Là où une couche opaque écrase ce qui se trouve en dessous, le glacis le sublime.' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:1')::uuid, id, 1, 'Histoire', 'Cinq siècles de glacis', 'L''histoire du glacis est indissociable de celle de la peinture à l''huile elle-même. Au début du XVe siècle, les frères Van Eyck perfectionnent la technique de la peinture à l''huile en Flandre. Jan van Eyck, en particulier, pousse le glacis à un niveau de maîtrise inégalé. Son retable de L''Agneau Mystique (1432) présente des glacis superposés qui donnent aux rouges et aux bleus une intensité jamais vue auparavant. Chaque couleur semble émettre sa propre lumière.

Au XVIe siècle, les peintres vénitiens — Titien, Véronèse, Tintoret — adoptent et transforment la technique. Titien aurait superposé jusqu''à trente glacis sur certaines zones de ses tableaux. Il utilisait des glacis chauds sur des fonds froids pour créer des carnations d''une sensualité troublante. Sa technique, appelée "velatura" en italien, consistait à voiler progressivement la surface de couches toujours plus transparentes.

Rubens, au XVIIe siècle, systématise l''usage du glacis dans la peinture flamande baroque. Il applique des glacis sur des empâtements blancs pour créer des rehauts de lumière spectaculaires. Rembrandt, son contemporain hollandais, utilise le glacis de manière radicalement différente : il le pose sur des empâtements très épais (impasto) pour créer des effets de clair-obscur dramatiques où la lumière semble jaillir de l''obscurité.

Au XIXe siècle, les peintres académiques comme Ingres perpétuent la tradition du glacis pour la finition des portraits. Les Impressionnistes, en revanche, rejettent largement cette technique au profit de la touche directe et de la peinture alla prima. Mais au XXe siècle, les peintres réalistes et hyperréalistes redécouvrent le glacis pour sa capacité à produire des effets de profondeur photoréalistes.' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:2')::uuid, id, 2, 'Matériaux', 'Chimie et matériaux du glacis', 'Le choix du médium est crucial. Pour la peinture à l''huile, l''huile de lin clarifiée est le liant traditionnel. Elle jaunit légèrement avec le temps mais offre une excellente transparence. L''huile de noix jaunit moins et était préférée par les grands maîtres pour les glacis clairs. L''huile de carthame est encore plus stable mais plus coûteuse.

Les résines naturelles comme la résine dammar ou la résine mastic sont souvent ajoutées au médium à glacis. Elles augmentent la brillance, la dureté du film et réduisent le temps de séchage. Un médium à glacis classique se compose d''une part de résine dammar dissoute dans de l''essence de térébenthine, mélangée à de l''huile de lin standolie (pré-polymérisée par chauffage).

Pour l''acrylique, les médiums glacis sont à base de liant acrylique dilué dans de l''eau avec des agents mouillants qui améliorent la fluidité. Ils permettent des transparences remarquables sans les problèmes de jaunissement de l''huile. Le médium brillant acrylique dilué à 50% avec de l''eau constitue un excellent glacis pour débuter.

Le choix des pigments est tout aussi déterminant. Seuls certains pigments sont suffisamment transparents pour réaliser des glacis efficaces. Les pigments opaques (comme le blanc de titane, les cadmiums ou l''ocre jaune) ne conviennent pas — ils produiraient un voile laiteux et non un glacis transparent. Les pigments idéaux pour le glacis sont les laques organiques (alizarine cramoisie, laque de garance, jaune indien), les phtalocyanines (bleu et vert), les terres naturelles (en couche très fine), le jaune de Naples, et le noir d''ivoire (pour les glacis sombres).

Une astuce de peintre confirmé : ajouter une micro-pointe de blanc de zinc (pas de titane !) dans un glacis peut le rendre légèrement laiteux tout en conservant sa transparence. Cela produit un effet vaporeux très utile pour les ciels et les lointains atmosphériques.' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:3')::uuid, id, 3, 'Préparation', 'Préparer la surface avant le glacis', 'La réussite d''un glacis dépend à 50% de la qualité de la surface sous-jacente. La couche sur laquelle on glace doit être parfaitement sèche — au moins 48 heures pour l''acrylique, et jusqu''à 2 semaines pour l''huile selon l''épaisseur. Un test simple : poser le dos de la main sur la surface. Si elle est froide ou collante, elle n''est pas sèche.

La surface doit être impeccablement propre. La moindre poussière, le moindre cheveu sera piégé dans le glacis et restera visible. Nettoyer la surface avec un chiffon doux légèrement humide, ou mieux, avec un pinceau propre et sec. Les peintres professionnels travaillent dans un atelier soigneusement dépoussiéré avant une séance de glacis.

Si la sous-couche présente des empâtements, le glacis va s''accumuler dans les creux et glisser sur les reliefs. Cela peut produire un beau effet de vieillissement, mais pour un glacis uniforme, la surface doit être lisse. On peut poncer très légèrement au papier de verre grain 800 à 1200 pour égaliser la surface avant de glacer.' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:4')::uuid, id, 4, 'Tutoriel', 'Tutoriel pas à pas : réaliser son premier glacis', 'Étape 1 — Préparer le médium : dans un petit godet, mélanger 2 parts d''huile de lin standolie avec 1 part d''essence de térébenthine. Ajouter éventuellement 1/2 part de résine dammar dissoute pour plus de brillance.

Étape 2 — Prélever une très petite quantité de couleur (l''équivalent d''un grain de riz) et la déposer sur la palette. Ajouter 5 à 10 fois son volume de médium. Le mélange doit ressembler à de l''encre colorée, pas à de la peinture.

Étape 3 — Charger un pinceau souple (martre ou synthétique doux) et l''essorer légèrement sur un chiffon. Le pinceau doit être chargé mais pas dégoulinant.

Étape 4 — Appliquer le glacis en une passe continue, sans revenir. Travailler dans un seul sens, de gauche à droite pour les droitiers. La couche doit être parfaitement uniforme.

Étape 5 — Avec un pinceau propre et sec (un blaireau ou un pinceau éventail), tapoter très légèrement la surface pour éliminer les bulles d''air et uniformiser la couche. Ne pas frotter, juste tamponner.

Étape 6 — Laisser sécher 24 à 48 heures dans un endroit sans poussière, à température ambiante. Ne jamais accélérer le séchage avec un sèche-cheveux — cela ferait cloquer le glacis.

Étape 7 — Évaluer le résultat. Si la teinte est trop faible, appliquer un second glacis identique après séchage complet. Trois glacis fins valent toujours mieux qu''un seul épais.' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:5')::uuid, id, 5, 'Erreurs', 'Les 7 erreurs courantes du glacis', 'Erreur n°1 — Appliquer sur une couche pas assez sèche. Résultat : le glacis se mélange à la sous-couche et devient opaque. La transparence est perdue.

Erreur n°2 — Utiliser trop de couleur. Un glacis doit être transparent. Si on voit la couleur du glacis avant de voir la sous-couche, il y a trop de pigment.

Erreur n°3 — Revenir sur le glacis en cours de séchage. Dès que le glacis commence à "tirer" (devenir poisseux), il ne faut plus y toucher. Toute retouche créera des traces et des marbrures.

Erreur n°4 — Utiliser des pigments opaques. Un glacis au blanc de titane n''est pas un glacis, c''est un voile. Réserver les pigments opaques pour les empâtements.

Erreur n°5 — Appliquer un glacis trop épais. Plus un glacis est épais, plus il risque de craqueler en séchant. Les glacis épais jaunissent également davantage.

Erreur n°6 — Négliger la règle du "gras sur maigre". Si la sous-couche est plus grasse que le glacis, le glacis va craqueler. Toujours ajouter plus de médium dans le glacis que dans la sous-couche.

Erreur n°7 — Travailler dans un environnement poussiéreux. Chaque poussière sera emprisonnée dans le glacis et visible pour toujours.' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:6')::uuid, id, 6, 'Avancé', 'Glacis superposés : la maîtrise avancée', 'La superposition de glacis est l''étape ultime de la maîtrise. Les grands maîtres superposaient couramment 5 à 10 glacis, parfois jusqu''à 30 pour les zones de carnation les plus délicates. Chaque couche doit être parfaitement sèche avant la suivante.

La règle d''or de la superposition : commencer par les couleurs chaudes, terminer par les froides. Un glacis bleu sur un fond orangé crée une vibration optique que l''on ne peut obtenir autrement. Les ombres des portraits de Rembrandt sont construites sur ce principe : fond chaud, glacis froid par-dessus.

Pour contrôler la saturation, alterner des glacis de couleurs complémentaires. Un glacis vert sur un fond rouge assombrit et neutralise progressivement la teinte sans la rendre terne — contrairement à un mélange direct sur palette qui produirait un gris sale.

La technique du "glacis à l''essence" consiste à diluer la couleur uniquement dans de l''essence de térébenthine, sans huile. Ces glacis ultra-maigres sèchent en quelques heures et peuvent être superposés rapidement. Ils sont parfaits pour les premières couches de glacis, mais doivent être suivis de glacis plus gras pour respecter la règle du "gras sur maigre".' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:7')::uuid, id, 7, 'Arts', 'Les grands maîtres du glacis', 'Jan van Eyck (1390-1441) — Le père du glacis à l''huile. Ses portraits comme "L''Homme au turban rouge" ou "Les Époux Arnolfini" présentent des glacis d''une perfection technique jamais égalée. Chaque perle, chaque reflet sur le métal est construit par superposition de glacis transparents.

Titien (1488-1576) — Le maître vénitien du glacis coloré. Sa technique de la "velatura" consistait à appliquer des glacis extrêmement dilués qui modifiaient subtilement la teinte sous-jacente sans jamais la masquer. Ses derniers tableaux, presque monochromes en dessous, sont entièrement construits par glacis.

Rembrandt (1606-1669) — Le génie du glacis sur empâtement. Il appliquait d''abord des empâtements très épais (parfois au couteau) puis les recouvrait de glacis transparents qui s''accumulaient dans les creux. Cette technique produit un effet tridimensionnel saisissant où la lumière semble émaner de l''intérieur de la peinture.

Vermeer (1632-1675) — Le maître de la lumière diffuse. Ses intérieurs doivent leur luminosité exceptionnelle à des glacis superposés de bleu et de jaune qui créent une lumière douce et enveloppante. Sa "Jeune Fille à la perle" doit l''éclat de sa perle à un unique glacis blanc sur fond gris.' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:glacis:8')::uuid, id, 8, 'Conservation', 'Conservation et vieillissement des glacis', 'Le principal ennemi des glacis est le jaunissement. L''huile de lin jaunit naturellement avec le temps, surtout à l''obscurité. Un glacis clair peut ainsi virer au jaune-brun en quelques décennies. C''est pourquoi les restaurateurs utilisent aujourd''hui des médiums synthétiques non jaunissants.

Les glacis anciens sont extrêmement fragiles. Ils ne doivent jamais être nettoyés avec des solvants, sous peine de les dissoudre. La restauration des glacis est l''une des opérations les plus délicates de la conservation de peinture.

Pour protéger un glacis, appliquer un vernis final une fois le tableau parfaitement sec (6 à 12 mois pour l''huile). Le vernis protège le glacis des poussières, des UV et des variations d''humidité. Choisir un vernis réversible (à base de résine acrylique) pour permettre une restauration future.' FROM public.knowledge_sheet WHERE slug = 'glacis';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'glacis' AND t.slug = 'transparence' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'glacis' AND t.slug = 'huile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'glacis' AND t.slug = 'couches' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'glacis' AND t.slug = 'profondeur' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'glacis' AND t.slug = 'medium' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'glacis' AND t.slug = 'van-eyck' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'glacis' AND t.slug = 'rembrandt' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'glacis' AND t.slug = 'superposition' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:impasto:0')::uuid, id, 0, 'Définition', 'Qu''est-ce que l''impasto ?', 'L''impasto (de l''italien impastare, "pétrir") consiste à appliquer la peinture en couche épaisse, directement sortie du tube ou très peu diluée. Contrairement aux techniques de glacis qui recherchent la transparence et la planéité, l''impasto revendique la présence physique de la matière picturale. Les coups de brosse ou de couteau restent visibles et créent un relief tridimensionnel qui capte la lumière réelle de la pièce.

L''effet est double : d''une part, la texture en relief crée des ombres portées microscopiques qui enrichissent la perception visuelle ; d''autre part, la surface irrégulière accroche la lumière différemment selon l''angle de vue, donnant au tableau une vie changeante au fil de la journée. C''est cette qualité sculpturale qui distingue l''impasto des techniques de peinture lisse.

Physiquement, un impasto réussi repose sur trois facteurs : la viscosité de la peinture (qui doit tenir le relief sans s''affaisser), l''outil utilisé (brosse dure, couteau, spatule) et le geste du peintre (rapide et décidé). Une peinture trop liquide s''étalera ; une peinture trop épaisse se craquellera en séchant.' FROM public.knowledge_sheet WHERE slug = 'impasto';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:impasto:1')::uuid, id, 1, 'Histoire', 'De Rembrandt à l''expressionnisme abstrait', 'Rembrandt (1606-1669) est l''un des premiers grands utilisateurs de l''impasto. Il appliquait d''épaisses couches de blanc de plomb pour les rehauts de lumière — cols de dentelle, reflets sur le métal, perles — qui semblent littéralement jaillir du tableau. Ses autoportraits tardifs montrent des empâtements si épais qu''ils en deviennent presque abstraits vus de près.

Vincent van Gogh (1853-1890) a poussé la technique à son paroxysme émotionnel. Dans "La Nuit étoilée" ou "Les Tournesols", chaque coup de pinceau est un événement. La peinture est appliquée en virgules épaisses qui suivent le mouvement de la main, créant un tourbillon d''énergie. Van Gogh utilisait la peinture directement du tube, sans dilution, ce qui explique la fraîcheur et l''immédiateté de sa touche.

Au XXe siècle, l''impasto devient un langage à part entière. Les expressionnistes abstraits américains — Jackson Pollock, Willem de Kooning, Franz Kline — utilisent des empâtements monumentaux. De Kooning appliquait la peinture au couteau en couches si épaisses qu''elles mettaient des années à sécher complètement. Frank Auerbach, peintre britannique, construit ses portraits par accumulation de dizaines de couches d''impasto, créant des surfaces presque sculpturales.' FROM public.knowledge_sheet WHERE slug = 'impasto';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:impasto:2')::uuid, id, 2, 'Outils', 'Les outils de l''impasto', 'Le couteau à peindre est l''outil roi de l''impasto. Sa lame flexible en acier permet de prélever, d''étaler et de sculpter la peinture comme du beurre. Les couteaux en forme de losange (pointe) sont les plus polyvalents. Les couteaux droits (spatule) conviennent aux grands surfaces. La pression exercée, l''angle de la lame et la vitesse du geste déterminent l''aspect final de l''empâtement.

Les brosses dures en soie de porc sont idéales pour l''impasto à l''huile. Contrairement aux pinceaux souples en martre, elles permettent de déposer une charge importante de peinture et de travailler la matière sans s''écraser. Les pinceaux éventails et les brosses à pocher créent des textures spécifiques (pointillés, stries).

Les médiums d''empâtement (gels, cires, médiums structurés) permettent d''épaissir la peinture sans en altérer la couleur. Les gels acryliques existent en différentes viscosités (souple, lourd, extra-lourd) et peuvent être mélangés directement à la peinture. Pour l''huile, les médiums oléo-résineux et les cires (medium de Venetia, cire d''abeille) donnent du corps à la pâte.' FROM public.knowledge_sheet WHERE slug = 'impasto';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:impasto:3')::uuid, id, 3, 'Tutoriel', 'Tutoriel : peindre un paysage en impasto', 'Étape 1 — Préparer sa palette : disposer les couleurs en tas généreux. Pour l''impasto, on consomme 3 à 5 fois plus de peinture que pour une technique classique.

Étape 2 — Ébaucher les grandes masses avec une brosse large et de la peinture légèrement diluée. Cette sous-couche permet de ne pas avoir à couvrir la toile blanche en impasto.

Étape 3 — Commencer par le fond (ciel, lointains) avec des empâtements modérés. Plus on avance vers le premier plan, plus on épaissit la matière.

Étape 4 — Pour le premier plan, prélever la peinture au couteau et l''étaler d''un geste ferme. Ne pas hésiter à laisser des crêtes, des stries. Varier l''angle du couteau pour créer différents effets.

Étape 5 — Les rehauts de lumière se posent en dernier, en empâtement maximal. C''est le blanc le plus épais qui captera la lumière réelle.

Étape 6 — Laisser sécher plusieurs semaines. Ne jamais empiler du frais sur du sec en impasto — les couches se décolleraient.' FROM public.knowledge_sheet WHERE slug = 'impasto';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:impasto:4')::uuid, id, 4, 'Erreurs', 'Les erreurs à éviter', 'Erreur n°1 — Peinture trop diluée. L''impasto exige une peinture peu ou pas diluée. Si la peinture coule, ce n''est plus de l''impasto.

Erreur n°2 — Surcharger la toile. Un impasto trop épais (plus de 3-4 mm) peut ne jamais sécher complètement, ou se craqueler en séchant de l''extérieur vers l''intérieur.

Erreur n°3 — Empâter sur une couche trop grasse. Respecter la règle du "gras sur maigre" même en impasto : les sous-couches doivent être plus maigres que les empâtements finaux.

Erreur n°4 — Négliger la composition. L''impasto attire l''œil. Un empâtement mal placé déséquilibre le tableau. Réserver les plus forts reliefs aux points focaux.

Erreur n°5 — Utiliser des pigments bon marché. Les pigments de faible qualité contiennent trop de charge (craie, baryte) et produisent des empâtements ternes et cassants.' FROM public.knowledge_sheet WHERE slug = 'impasto';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:impasto:5')::uuid, id, 5, 'Maîtres', 'Les grands maîtres de l''impasto', 'Rembrandt — Le maître du clair-obscur empâté. Ses autoportraits tardifs (1659-1669) présentent des empâtements qui semblent jaillir de l''obscurité.

Van Gogh — L''impasto comme expression émotionnelle. "La Nuit étoilée" (1889) est un tourbillon d''empâtements qui donne vie au ciel.

Frank Auerbach — L''extrême de l''accumulation. Ses portraits sont construits par superposition de dizaines de couches d''impasto, créant des reliefs de plusieurs centimètres.

Lucian Freud — L''impasto au service de la chair. Ses nus présentent des empâtements qui restituent la texture même de la peau.

Jackson Pollock — L''impasto par projection. Ses drippings sont une forme d''empêtement aérien où la peinture atterrit en couches superposées.' FROM public.knowledge_sheet WHERE slug = 'impasto';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:impasto:6')::uuid, id, 6, 'Conservation', 'Conservation des empâtements', 'Les empâtements à l''huile peuvent mettre des années à sécher complètement. Un impasto de 5 mm peut rester mou au cœur pendant 5 à 10 ans. Ne jamais vernir un impasto avant séchage complet.

La poussière est l''ennemie des empâtements : elle s''accumule dans les creux et les reliefs. Un dépoussiérage délicat au pinceau doux est recommandé une fois par an.

Les craquelures de séchage sont normales dans les très forts empâtements. Elles font partie de l''esthétique de la technique. Pour les éviter, ajouter un médium qui ralentit le séchage et améliore l''élasticité du film.' FROM public.knowledge_sheet WHERE slug = 'impasto';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'impasto' AND t.slug = 'texture' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'impasto' AND t.slug = 'relief' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'impasto' AND t.slug = 'huile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'impasto' AND t.slug = 'acrylique' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'impasto' AND t.slug = 'matiere' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'impasto' AND t.slug = 'van-gogh' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'impasto' AND t.slug = 'rembrandt' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'impasto' AND t.slug = 'couteau' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:sfumato:0')::uuid, id, 0, 'Définition', 'Qu''est-ce que le sfumato ?', 'Le mot sfumato vient de l''italien "fumo" (fumée) et du verbe "sfumare" (s''évaporer, se dissiper comme de la fumée). En peinture, il désigne la technique qui consiste à estomper les contours et les transitions entre les tons de manière si subtile qu''aucune ligne ou bordure nette n''est perceptible. Le passage de la lumière à l''ombre se fait de façon continue, sans rupture.

Léonard de Vinci décrivait lui-même le sfumato comme "sans lignes ni contours, à la façon de la fumée". Il considérait que la nature ne connaît pas de lignes — les contours nets sont une abstraction de l''esprit humain. Le sfumato vise à restituer la perception naturelle où les formes se fondent les unes dans les autres.

Sur le plan optique, le sfumato exploite le principe de la diffraction de la lumière aux bords des objets. Dans la réalité, aucun contour n''est parfaitement net — il existe toujours une zone de transition, infime mais réelle. Le sfumato amplifie délibérément cette zone de transition pour créer une atmosphère de mystère et de douceur.

Le sfumato se distingue du simple dégradé par son intention : là où le dégradé est une transition mécanique entre deux valeurs, le sfumato est une dissolution progressive de la forme elle-même dans l''espace qui l''entoure.' FROM public.knowledge_sheet WHERE slug = 'sfumato';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:sfumato:1')::uuid, id, 1, 'Histoire', 'Léonard et le sfumato', 'Léonard de Vinci (1452-1519) is l''inventeur et le maître absolu du sfumato. Il a passé des années à développer cette technique, étudiant l''optique, la perception visuelle et la manière dont la lumière se diffuse dans l''atmosphère. Ses carnets contiennent de nombreuses notes sur la "perspective aérienne" — l''idée que les objets lointains apparaissent plus flous et plus bleutés à cause de l''atmosphère interposée.

La Joconde (1503-1519) est l''exemple le plus célèbre de sfumato. Le sourire de Mona Lisa doit son mystère à l''absence totale de contour net autour des lèvres et des yeux. Les coins de la bouche se fondent dans la chair environnante, rendant l''expression insaisissable. C''est cette ambiguïté visuelle qui fascine depuis cinq siècles.

Dans La Vierge aux rochers (1483-1486), le sfumato est utilisé pour créer une atmosphère mystique dans la grotte. Les personnages émergent doucement de l''obscurité, leurs contours se dissolvant dans la pénombre du fond rocheux.

Après Léonard, le sfumato a été adopté par ses élèves (Bernardino Luini, Giovanni Antonio Boltraffio) puis par Corrège et Raphaël. Au XVIIe siècle, le Caravage utilise un sfumato dramatique dans ses clairs-obscurs. Au XIXe siècle, les Symbolistes comme Odilon Redon redécouvrent le sfumato pour ses qualités oniriques.' FROM public.knowledge_sheet WHERE slug = 'sfumato';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:sfumato:2')::uuid, id, 2, 'Technique', 'Comment réaliser un sfumato', 'Le sfumato se pratique exclusivement sur une surface encore fraîche ou semi-sèche. La peinture doit pouvoir se travailler, se fondre, s''estomper sans laisser de traces. C''est pourquoi il est traditionnellement associé à la peinture à l''huile, dont le temps de séchage lent permet de longues séances de travail.

Le pinceau blaireau est l''outil de prédilection. Ses poils extrêmement doux permettent d''estomper sans rayer la surface. On peut aussi utiliser un doigt propre (technique traditionnelle des peintres de la Renaissance), un chiffon doux, ou un pinceau éventail sec.

La superposition de glacis ultra-fins est la deuxième composante essentielle. Chaque glacis atténue le contraste de la couche précédente. Après 5 à 10 glacis successifs, les transitions deviennent imperceptibles. C''est un travail de patience : Léonard aurait passé des mois sur le seul visage de La Joconde.' FROM public.knowledge_sheet WHERE slug = 'sfumato';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:sfumato:3')::uuid, id, 3, 'Tutoriel', 'Tutoriel : sfumato sur un portrait', 'Étape 1 — Établir le dessin et les valeurs principales en grisaille légère. Les traits doivent être précis mais pas trop marqués.

Étape 2 — Modeler les volumes avec des glacis de gris et de terre, en veillant à ne jamais créer de contour dur.

Étape 3 — Travailler les transitions avec un blaireau sec. Tapoter doucement la zone de jonction entre deux valeurs.

Étape 4 — Pour les zones d''ombre profonde (orbites, commissures), estomper vers l''extérieur. L''ombre doit sembler s''évaporer dans la lumière.

Étape 5 — Évaluer le résultat à distance. Le sfumato se juge à 2-3 mètres, pas le nez sur la toile.' FROM public.knowledge_sheet WHERE slug = 'sfumato';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:sfumato:4')::uuid, id, 4, 'Erreurs', 'Les erreurs à éviter', 'Erreur n°1 — Trop estomper. Un sfumato excessif donne un effet "flou de bougé" peu flatteur. Les formes doivent rester lisibles.

Erreur n°2 — Travailler sur une couche déjà sèche. L''estompage sur le sec crée des traces et des marbrures impossibles à rattraper.

Erreur n°3 — Négliger le dessin sous-jacent. Le sfumato adoucit, il ne corrige pas. Un mauvais dessin restera mauvais, même flouté.

Erreur n°4 — Utiliser des pinceaux sales. La moindre trace de couleur parasite sera étalée sur toute la zone estompée.' FROM public.knowledge_sheet WHERE slug = 'sfumato';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'sfumato' AND t.slug = 'flou' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'sfumato' AND t.slug = 'degrade' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'sfumato' AND t.slug = 'huile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'sfumato' AND t.slug = 'portrait' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'sfumato' AND t.slug = 'leonard' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'sfumato' AND t.slug = 'renaissance' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'sfumato' AND t.slug = 'estompage' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:grisaille:0')::uuid, id, 0, 'Définition', 'Qu''est-ce que la grisaille ?', 'La grisaille (du français "gris") est une peinture exécutée intégralement en nuances de gris — noir, blanc, et tous leurs mélanges intermédiaires. Elle constitue une étape préparatoire fondamentale dans la technique de peinture par couches successives (glacis).

Son rôle est double : d''une part, établir le dessin et la composition ; d''autre part, définir précisément toutes les valeurs lumineuses du tableau, des ombres les plus profondes aux lumières les plus éclatantes. Une fois la grisaille achevée et sèche, les couleurs sont appliquées par-dessus sous forme de glacis transparents.

Cette séparation radicale entre le travail de la valeur (grisaille) et celui de la couleur (glacis) est l''une des grandes inventions de la peinture occidentale. Elle permet au peintre de résoudre tous les problèmes de dessin et de modelé avant même de se préoccuper de la couleur.' FROM public.knowledge_sheet WHERE slug = 'grisaille';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:grisaille:1')::uuid, id, 1, 'Histoire', 'La grisaille à travers les siècles', 'Les Flamands du XVe siècle (Van Eyck, Van der Weyden, Memling) utilisaient systématiquement la grisaille comme sous-couche. Leurs tableaux étaient d''abord entièrement peints en valeurs de gris, puis colorés par glacis. Cette méthode explique la perfection de leur modelé.

En Italie, les peintres de fresques utilisaient une variante appelée "verdaccio" — une grisaille teintée de vert (terre verte) qui servait de sous-couche pour les carnations. Cette teinte verdâtre, transparente sous les glacis roses et ocres, produisait des chairs d''un réalisme saisissant.

Au XVIIe siècle, Rubens systématise la grisaille dans son atelier. Ses esquisses à l''huile (les "modelli") sont souvent de pures grisailles, destinées à être présentées au commanditaire avant l''exécution du tableau définitif en couleurs.

La grisaille n''est pas qu''une étape préparatoire : certains artistes en ont fait une fin en soi. Les volets extérieurs des retables flamands sont souvent peints en grisaille pour imiter la sculpture de pierre (trompe-l''œil). Au XXe siècle, Picasso a réalisé son chef-d''œuvre "Guernica" (1937) en quasi-grisaille.' FROM public.knowledge_sheet WHERE slug = 'grisaille';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:grisaille:2')::uuid, id, 2, 'Palette', 'La palette de la grisaille', 'La palette classique se compose de : blanc de titane, noir d''ivoire, et éventuellement une terre d''ombre ou une terre de Sienne pour réchauffer légèrement les gris. Éviter le noir de vigne (trop bleuté) qui donne des gris froids peu flatteurs.

Certains peintres ajoutent une pointe de bleu (outremer) et de brun (terre de Sienne brûlée) dans leur grisaille pour obtenir des gris colorés plus subtils. Cette "grisaille colorée" offre plus de richesse à l''étape du glacis.

Pour la grisaille acrylique, le noir de Mars (PBk11) est recommandé car il est plus neutre que le noir d''ivoire. Le médium mat permet de contrôler la brillance et d''obtenir une surface idéale pour les glacis ultérieurs.' FROM public.knowledge_sheet WHERE slug = 'grisaille';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:grisaille:3')::uuid, id, 3, 'Tutoriel', 'Tutoriel : peindre une nature morte en grisaille', 'Étape 1 — Établir un dessin précis au fusain ou au crayon sur la toile apprêtée. Fixer le dessin.

Étape 2 — Préparer 5 valeurs de gris sur la palette : blanc pur, gris clair, gris moyen, gris foncé, noir. C''est la gamme de valeurs qui servira pour tout le tableau.

Étape 3 — Poser les grandes masses : fond en gris moyen, ombres en gris foncé, lumières en blanc. Ne pas détailler à ce stade.

Étape 4 — Modeler les volumes en travaillant les transitions entre les valeurs. Le pinceau doit être propre pour fondre les passages.

Étape 5 — Ajouter les détails fins (reflets, textures) en dernier, avec les valeurs extrêmes (blanc pur, noir).

Étape 6 — Laisser sécher complètement (48h minimum) avant d''appliquer le premier glacis de couleur.' FROM public.knowledge_sheet WHERE slug = 'grisaille';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:grisaille:4')::uuid, id, 4, 'Erreurs', 'Erreurs à éviter', 'Erreur n°1 — Empâter la grisaille. Elle doit rester fine et lisse, sinon les glacis s''accumuleront dans les creux et glisseront sur les bosses.

Erreur n°2 — Utiliser des contrastes excessifs. La grisaille doit couvrir toute la gamme des valeurs, mais sans aller jusqu''au blanc pur partout — réserver les extrêmes aux points focaux.

Erreur n°3 — Ne pas laisser sécher assez longtemps. Un glacis sur une grisaille encore fraîche se mélange et perd sa transparence.' FROM public.knowledge_sheet WHERE slug = 'grisaille';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'grisaille' AND t.slug = 'monochrome' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'grisaille' AND t.slug = 'gris' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'grisaille' AND t.slug = 'sous-couche' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'grisaille' AND t.slug = 'valeurs' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'grisaille' AND t.slug = 'preparation' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'grisaille' AND t.slug = 'glacis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:alla-prima:0')::uuid, id, 0, 'Définition', 'Qu''est-ce que l''alla prima ?', 'Alla prima signifie « au premier jet » en italien. Le peintre achève son tableau en une seule séance de travail, sans attendre le séchage entre les couches. Les couleurs sont appliquées « dans le frais » (wet-on-wet), se mélangeant directement sur la toile.

Cette approche s''oppose à la technique par couches successives (glacis sur grisaille) qui peut prendre des semaines. L''alla prima exige une exécution rapide, sûre, et une bonne planification mentale du tableau avant de commencer.

L''alla prima n''est pas une technique de débutant — c''est au contraire une approche qui requiert une excellente maîtrise du dessin et de la couleur, car il n''y a pas de droit à l''erreur : une fois la peinture appliquée, elle ne peut pas être corrigée après séchage sans repeindre entièrement la zone.' FROM public.knowledge_sheet WHERE slug = 'alla-prima';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:alla-prima:1')::uuid, id, 1, 'Histoire', 'De Frans Hals aux Impressionnistes', 'Frans Hals (1582-1666), le grand portraitiste hollandais, est considéré comme l''un des précurseurs de l''alla prima. Ses portraits aux touches vives et apparentes étaient peints en une seule séance de pose — une prouesse technique sidérante.

Diego Velázquez (1599-1660) pratiquait également une forme d''alla prima dans ses portraits de cour. Sa touche libre et assurée, visible dans Les Ménines, donne une impression de spontanéité qui influencera les générations futures.

Au XIXe siècle, John Singer Sargent (1856-1925) porte l''alla prima à un niveau de virtuosité inégalé. Ses portraits mondains sont exécutés en 2 à 3 heures, chaque coup de pinceau étant définitif. Il disait : « Un portrait est une peinture où il y a quelque chose qui ne va pas dans la bouche. »

Les Impressionnistes (Monet, Renoir, Pissarro) adoptent l''alla prima comme méthode de travail principale, car elle seule permet de capturer les effets changeants de la lumière naturelle. Monet peignait parfois 3 à 4 toiles différentes dans la même journée pour suivre le soleil.' FROM public.knowledge_sheet WHERE slug = 'alla-prima';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:alla-prima:2')::uuid, id, 2, 'Tutoriel', 'Tutoriel : peindre une nature morte alla prima', 'Étape 1 — Préparer sa palette avec toutes les couleurs nécessaires, en tas généreux. On ne veut pas perdre de temps à refaire des mélanges en cours de séance.

Étape 2 — Ébaucher la composition au pinceau fin et à la peinture diluée (essence de térébenthine). Ce tracé maigre sèche en quelques minutes.

Étape 3 — Poser les grandes masses colorées rapidement, sans se soucier des détails. Couvrir toute la toile. C''est l''étape du « blocage ».

Étape 4 — Travailler du général au particulier : affiner les volumes, poser les demi-teintes, puis les ombres, puis les lumières.

Étape 5 — Les rehauts finaux (touches de lumière) sont posés en dernier, en empâtement généreux.

Étape 6 — Signer. Poser les pinceaux. Ne plus toucher à rien. L''alla prima se gâche quand on « bricole » trop longtemps.' FROM public.knowledge_sheet WHERE slug = 'alla-prima';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:alla-prima:3')::uuid, id, 3, 'Erreurs', 'Les erreurs à éviter en alla prima', 'Erreur n°1 — Vouloir trop bien faire. L''alla prima récompense l''audace, pas la prudence. Accepter l''imperfection.

Erreur n°2 — Utiliser trop de médium. L''alla prima exige une peinture peu diluée. Trop de médium rend la surface glissante et empêche les superpositions.

Erreur n°3 — S''attarder sur un détail. Si on passe 30 minutes sur un œil pendant que le reste du visage sèche, l''harmonie est perdue.

Erreur n°4 — Vouloir corriger une zone sèche. On ne retouche pas un alla prima le lendemain. Si c''est raté, on recommence une nouvelle toile.' FROM public.knowledge_sheet WHERE slug = 'alla-prima';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:alla-prima:4')::uuid, id, 4, 'Maîtres', 'Les grands maîtres de l''alla prima', 'Frans Hals — L''inventeur de la touche visible et rapide. Ses portraits de la Bohème hollandaise sont des leçons de virtuosité gestuelle.

John Singer Sargent — Le maître absolu du portrait alla prima. Son tableau « Carnation, Lily, Lily, Rose » (1885) fut peint en plein air, chaque soir au crépuscule, pendant des semaines.

Claude Monet — L''alla prima au service de la lumière. Ses séries (Meules, Cathédrale de Rouen) sont des exercices de capture de l''instant lumineux.

Richard Schmid (1934-2021) — Le grand représentant contemporain de l''alla prima. Ses paysages et portraits sont exécutés en une seule séance avec une maîtrise époustouflante.' FROM public.knowledge_sheet WHERE slug = 'alla-prima';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alla-prima' AND t.slug = 'direct' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alla-prima' AND t.slug = 'frais' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alla-prima' AND t.slug = 'huile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alla-prima' AND t.slug = 'rapide' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alla-prima' AND t.slug = 'expression' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alla-prima' AND t.slug = 'impressionnisme' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alla-prima' AND t.slug = 'spontaneite' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:frottis:0')::uuid, id, 0, 'Définition', 'Qu''est-ce qu''un frottis ?', 'Le frottis est une couche de peinture opacifiée (souvent avec un peu de blanc) appliquée en frottant avec un pinceau sec ou très peu chargé.

Contrairement au glacis transparent, le frottis est semi-opaque : il couvre partiellement la couche inférieure tout en la laissant transparaître.' FROM public.knowledge_sheet WHERE slug = 'frottis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:frottis:1')::uuid, id, 1, 'Usage', 'Quand utiliser le frottis ?', 'Idéal pour unifier des zones de valeurs proches, créer des transitions atmosphériques ou adoucir des contours trop durs.

Appliquer avec un pinceau éventail ou un blaireau en mouvements circulaires légers.' FROM public.knowledge_sheet WHERE slug = 'frottis';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'frottis' AND t.slug = 'mince' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'frottis' AND t.slug = 'transition' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'frottis' AND t.slug = 'huile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'frottis' AND t.slug = 'unifier' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:degrade:0')::uuid, id, 0, 'Technique humide', 'Dégradé dans le frais', 'Pour l''huile et l''acrylique, appliquer les deux couleurs côte à côte puis travailler la jonction avec un pinceau propre et sec en mouvements croisés.

À l''aquarelle, travailler sur papier humide : le pigment se diffuse naturellement. Incliner le support pour guider la migration.' FROM public.knowledge_sheet WHERE slug = 'degrade';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:degrade:1')::uuid, id, 1, 'Astuces', 'Éviter les erreurs', 'Ne pas sur-travailler la zone de transition : trop de passages créent de la boue. Laisser le mélange optique faire son travail.

Pour un dégradé régulier, diviser mentalement la zone en segments et traiter chaque transition l''une après l''autre.' FROM public.knowledge_sheet WHERE slug = 'degrade';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'degrade' AND t.slug = 'degrade' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'degrade' AND t.slug = 'transition' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'degrade' AND t.slug = 'fond' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'degrade' AND t.slug = 'ciel' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'degrade' AND t.slug = 'volume' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:lavis:0')::uuid, id, 0, 'Principe', 'Le lavis à l''aquarelle', 'Un lavis est une couche de couleur très diluée appliquée uniformément sur le papier. C''est la technique de base de l''aquarelle.

On distingue le lavis uniforme, le lavis dégradé (plus foncé en haut) et le lavis humide-sur-humide (bords diffus).' FROM public.knowledge_sheet WHERE slug = 'lavis';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:lavis:1')::uuid, id, 1, 'Pratique', 'Réussir un beau lavis', 'Préparer une quantité suffisante de mélange dilué. Travailler sur papier incliné à 15 degrés.

Appliquer en une seule passe, sans revenir. Laisser sécher complètement avant de superposer un nouveau lavis.' FROM public.knowledge_sheet WHERE slug = 'lavis';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'lavis' AND t.slug = 'aquarelle' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'lavis' AND t.slug = 'encre' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'lavis' AND t.slug = 'dilution' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'lavis' AND t.slug = 'fond' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'lavis' AND t.slug = 'transparence' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:blanc-titane:0')::uuid, id, 0, 'Propriétés', 'Un blanc de référence', 'Le blanc de titane (dioxyde de titane, PW6) offre la plus forte opacité parmi tous les blancs. Stable à la lumière et non toxique.

Inventé au début du XXe siècle, il a remplacé le blanc de plomb toxique. Pouvoir couvrant environ 10 fois supérieur au blanc de zinc.' FROM public.knowledge_sheet WHERE slug = 'blanc-titane';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:blanc-titane:1')::uuid, id, 1, 'Usage', 'Bonnes pratiques', 'Utiliser avec parcimonie dans les mélanges : trop de blanc de titane rend les couleurs crayeuses et froides.

Pour les glacis, préférer le blanc de zinc (PW4), plus transparent. Pour les empâtements, le blanc de titane est idéal.' FROM public.knowledge_sheet WHERE slug = 'blanc-titane';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'blanc-titane' AND t.slug = 'opacite' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'blanc-titane' AND t.slug = 'rehaut' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'blanc-titane' AND t.slug = 'melange' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'blanc-titane' AND t.slug = 'couvrant' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'blanc-titane' AND t.slug = 'base' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:0')::uuid, id, 0, 'Découverte', '1704 : l''accident qui changea la peinture', 'En 1704, à Berlin, le fabricant de couleurs Heinrich Diesbach travaille à la fabrication d''un rouge carmin à base de cochenille. Il lui manque de la potasse pour précipiter le colorant. Il emprunte de la potasse contaminée à l''alchimiste Johann Conrad Dippel — de la potasse qui avait été en contact avec du sang animal.

Quand Diesbach mélange cette potasse à son bain de cochenille, au lieu du rouge attendu, il obtient un bleu profond et intense. Le fer contenu dans le sang avait réagi avec les cyanures de la potasse pour former du ferrocyanure ferrique — le premier pigment bleu synthétique de l''histoire.

Ce bleu, d''abord appelé "Berliner Blau" (Bleu de Berlin), se répand rapidement dans toute l''Europe. Pour la première fois, les peintres disposent d''un bleu intense et abordable — le très coûteux outremer de lapis-lazuli perd enfin son monopole.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:1')::uuid, id, 1, 'Chimie', 'Structure chimique et formule', 'Le Bleu de Prusse is un ferrocyanure ferrique de formule Fe₄[Fe(CN)₆]₃ · xH₂O. C''est un composé de coordination où des ions ferreux Fe²⁺ sont liés à des groupes cyanure CN⁻, formant un réseau cristallin cubique dans lequel des ions ferriques Fe³⁺ occupent les interstices.

La couleur bleue profonde provient d''un transfert de charge entre les ions Fe²⁺ et Fe³⁺, un phénomène appelé "transfert d''intervalence". L''électron absorbe la lumière orangée-rouge (600-700 nm) en sautant d''un ion à l''autre, ce qui laisse passer les longueurs d''onde bleues.

Sa granulométrie est très fine (particules de 0,01 à 0,05 μm), ce qui explique son pouvoir colorant exceptionnel. Une quantité infime suffit à teinter fortement un blanc. Il est insoluble dans l''eau et dans les solvants organiques.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:2')::uuid, id, 2, 'HistoireArt', 'Impact sur l''histoire de l''art', 'L''arrivée du Bleu de Prusse sur le marché européen vers 1710 a démocratisé l''usage du bleu en peinture. Avant lui, le bleu était un luxe réservé aux mécènes fortunés (outremer) ou un compromis terne (azurite, smalt). Soudain, n''importe quel peintre pouvait s''offrir un bleu splendide.

Les peintres romantiques du XVIIIe et XIXe siècles — Gainsborough, Constable, Turner — l''adoptent pour leurs ciels et leurs paysages. Sa teinte froide convient parfaitement aux atmosphères tourmentées et aux effets de brume.

Au Japon, le Bleu de Prusse (appelé "bero-ai" — bleu de Berlin) est introduit au début du XIXe siècle. Hokusai l''utilise abondamment dans sa célèbre série des Trente-six vues du mont Fuji, notamment dans "La Grande Vague de Kanagawa" (1831).

Au XXe siècle, Picasso traverse une "période bleue" (1901-1904) où le Bleu de Prusse domine largement sa palette. Ces tableaux monochromes expriment la mélancolie et la pauvreté des marginaux de Barcelone et Paris.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:3')::uuid, id, 3, 'Propriétés', 'Propriétés physiques et optiques', 'Semi-transparent à transparent : idéal pour les glacis. Pouvoir colorant extrêmement élevé : une pointe suffit à teinter 10 fois son volume de blanc. Cette intensité est à la fois une force et un danger — le Bleu de Prusse domine tous les mélanges.

Excellente résistance à la lumière (Lightfastness I ou II selon les fabricants, soit la meilleure catégorie). Les œuvres au Bleu de Prusse ne passent pratiquement pas avec le temps.

Son séchage est moyen à l''huile, rapide à l''acrylique et à l''aquarelle. Sa texture est onctueuse et facile à travailler.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:4')::uuid, id, 4, 'Compatibilité', 'Compatibilités et incompatibilités', 'Compatible avec tous les médiums : huile, acrylique, aquarelle, gouache, tempera, pastel. En fresque, il est déconseillé car instable en milieu alcalin (la chaux le décompose).

Mélanges : avec les jaunes (ocre, cadmium), il donne des verts profonds de sous-bois. Avec les rouges, des violets sourds. Avec le blanc, des bleus ciel frais. Avec les terres, des ombres riches.

Ne pas mélanger avec des pigments à base de plomb ou de cuivre en grandes quantités — des réactions chimiques peuvent altérer la teinte à long terme.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:5')::uuid, id, 5, 'Comparaison', 'Comparaison avec les autres bleus', 'Bleu de Prusse (PB27) vs Outremer (PB29) : le Bleu de Prusse est plus froid, plus vert. L''outremer est plus chaud, plus violet. En mélange avec du blanc, le Bleu de Prusse donne des bleus frais et lumineux ; l''outremer donne des bleus plus sourds.

Bleu de Prusse (PB27) vs Bleu de Cobalt (PB28) : le cobalt est plus clair, plus opaque, plus cher. Le Bleu de Prusse est plus intense et plus économique.

Bleu de Prusse (PB27) vs Phtalocyanine de cuivre (PB15) : le phtalo est le remplaçant moderne — encore plus intense, plus transparent, plus stable chimiquement, mais sa teinte tire davantage vers le cyan.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:6')::uuid, id, 6, 'Usages', 'Usage par les grands maîtres', 'Hokusai (1760-1849) — Le maître japonais de l''estampe a fait du Bleu de Prusse la signature chromatique de ses paysages les plus célèbres, notamment "La Grande Vague" où le bleu profond contraste avec l''écume blanche.

Caspar David Friedrich (1774-1840) — Le peintre romantique allemand utilise le Bleu de Prusse for ses ciels crépusculaires et ses ambiances méditatives.

Pablo Picasso (1881-1973) — Sa "période bleue" (1901-1904) exploite les qualités psychologiques du bleu pour exprimer la mélancolie.

Yves Klein (1928-1962) — Bien qu''ayant créé son propre "International Klein Blue" (IKB) à base d''outremer, Klein admirait le Bleu de Prusse pour sa profondeur.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:7')::uuid, id, 7, 'Tutoriel', 'Tutoriel : peindre un ciel au Bleu de Prusse', 'Étape 1 — Sur une toile apprêtée blanche, appliquer un lavis très dilué de Jaune de Naples sur la moitié inférieure du ciel (horizon).

Étape 2 — Préparer un mélange de Bleu de Prusse + une pointe de Blanc de titane + médium. Appliquer au pinceau large du haut vers le bas.

Étape 3 — Dégradé : plus on descend vers l''horizon, plus on dilue le bleu. Le Bleu de Prusse est si intense qu''une dilution extrême suffit.

Étape 4 — Pour les nuages, prélever de la peinture au chiffon (retrait) dans le bleu encore frais. La blancheur du dessous apparaît.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:8')::uuid, id, 8, 'Sécurité', 'Toxicité et précautions', 'Le Bleu de Prusse est considéré comme peu toxique (aucune classification de danger selon le règlement CLP). Cependant, il peut libérer du cyanure d''hydrogène s''il est chauffé à très haute température (> 200°C) ou en présence d''acides forts.

Précautions standard : éviter l''inhalation de poussière lors du ponçage à sec. Ne pas chauffer. Ne pas ingérer. En utilisation normale, c''est un pigment très sûr.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:bleu-de-prusse:9')::uuid, id, 9, 'Cyanotype', 'Bleu de Prusse et cyanotype', 'Le Bleu de Prusse est le pigment qui se forme lors du procédé de cyanotype, inventé par John Herschel en 1842. Ce procédé photographique utilise des sels de fer qui, exposés aux UV, se transforment en Bleu de Prusse insoluble.

Les "cyanotypes" sont ces images monochromes bleues caractéristiques, utilisées notamment par les botanistes pour reproduire des planches d''herbier. La première femme photographe, Anna Atkins, a publié en 1843 un livre entièrement illustré de cyanotypes.

Le Bleu de Prusse est donc à la fois un pigment de peinture, un pigment photographique, et un médicament (il est utilisé comme antidote en cas d''empoisonnement au thallium ou au césium radioactif). Peu de pigments ont une histoire aussi riche.' FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'bleu-de-prusse' AND t.slug = 'bleu' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'bleu-de-prusse' AND t.slug = 'semi-transparent' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'bleu-de-prusse' AND t.slug = 'glacis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'bleu-de-prusse' AND t.slug = 'froid' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'bleu-de-prusse' AND t.slug = 'synthetique' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'bleu-de-prusse' AND t.slug = 'berlin' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'bleu-de-prusse' AND t.slug = 'hokusai' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'bleu-de-prusse' AND t.slug = 'picasso' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:jaune-naples:0')::uuid, id, 0, 'Origine', 'Un jaune historique', 'Le véritable Jaune de Naples (PY41) est un antimoniate de plomb utilisé depuis l''Antiquité. On le trouve dans les fresques de Pompéi.

Sa teinte chaude et sa texture onctueuse en font un favori des portraitistes. Les versions modernes sans plomb offrent une teinte proche sans toxicité.' FROM public.knowledge_sheet WHERE slug = 'jaune-naples';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:jaune-naples:1')::uuid, id, 1, 'Usage', 'Peindre avec le Jaune de Naples', 'Excellent pour les ciels de fin de journée, les chairs, les pierres chaudes. Se mélange magnifiquement avec les terres et les ocres.

En mélange avec du blanc, il produit des tons chair lumineux incomparables.' FROM public.knowledge_sheet WHERE slug = 'jaune-naples';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'jaune-naples' AND t.slug = 'jaune' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'jaune-naples' AND t.slug = 'opaque' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'jaune-naples' AND t.slug = 'chair' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'jaune-naples' AND t.slug = 'chaud' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'jaune-naples' AND t.slug = 'paysage' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:terre-sienne:0')::uuid, id, 0, 'Origine', 'Un pigment toscan', 'La Terre de Sienne tire son nom de Sienne, en Toscane, où cette argile riche en oxyde de fer est extraite depuis la Renaissance.

La version naturelle est brun-rouge chaud. La version brûlée est calcinée pour un rouge plus intense et opaque.' FROM public.knowledge_sheet WHERE slug = 'terre-sienne';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:terre-sienne:1')::uuid, id, 1, 'Usage', 'Polyvalence', 'Semi-transparente, parfaite pour les glacis chauds sur carnations. En mélange avec du blanc, donne des tons chair délicats.

Sert aussi pour les ombres de paysages. Compatible avec tous les médiums.' FROM public.knowledge_sheet WHERE slug = 'terre-sienne';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'terre-sienne' AND t.slug = 'terre' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'terre-sienne' AND t.slug = 'brun' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'terre-sienne' AND t.slug = 'chaud' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'terre-sienne' AND t.slug = 'naturel' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'terre-sienne' AND t.slug = 'glacis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:alizarine:0')::uuid, id, 0, 'Propriétés', 'Un rouge de glacis', 'Le L''Alizarine cramoisie (PR83) est un pigment organique synthétique dérivé de la garance naturelle.

Très transparente, idéale pour les glacis rouges profonds. Sa teinte froide tire vers le violet à l''éclaircissement.' FROM public.knowledge_sheet WHERE slug = 'alizarine';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:alizarine:1')::uuid, id, 1, 'Précautions', 'Stabilité', 'L''alizarine traditionnelle a une tenue à la lumière moyenne. Pour exposition, préférer les alternatives modernes (quinacridone).

Très intense : une pointe suffit pour teinter une grande quantité de blanc.' FROM public.knowledge_sheet WHERE slug = 'alizarine';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alizarine' AND t.slug = 'rouge' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alizarine' AND t.slug = 'transparent' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alizarine' AND t.slug = 'glacis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alizarine' AND t.slug = 'intense' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'alizarine' AND t.slug = 'violet' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:vert-emeraude:0')::uuid, id, 0, 'Propriétés', 'Un vert lumineux', 'Le Vert émeraude (PG18) est un vert transparent intense, très lumineux. Il ne ternit pas en séchant.

Sa transparence le rend parfait pour les glacis de paysage : superposé à un fond chaud, il crée des verts vibrants.' FROM public.knowledge_sheet WHERE slug = 'vert-emeraude';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:vert-emeraude:1')::uuid, id, 1, 'Mélanges', 'Harmonies', 'Avec du Jaune de Naples : verts printaniers. Avec Terre de Sienne : verts olive chauds. Avec Bleu de Prusse : verts profonds de sous-bois.

À l''aquarelle, c''est un vert de base indispensable tant il se mélange bien avec tous les autres pigments.' FROM public.knowledge_sheet WHERE slug = 'vert-emeraude';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vert-emeraude' AND t.slug = 'vert' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vert-emeraude' AND t.slug = 'transparent' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vert-emeraude' AND t.slug = 'paysage' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vert-emeraude' AND t.slug = 'vegetation' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vert-emeraude' AND t.slug = 'lumineux' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:ocre-jaune:0')::uuid, id, 0, 'Histoire', 'Un pigment préhistorique', 'L''ocre jaune est utilisé depuis la Préhistoire (peintures rupestres de Lascaux). C''est une argile riche en oxyde de fer.

Présent dans toutes les traditions picturales, de l''Égypte ancienne à la Renaissance italienne.' FROM public.knowledge_sheet WHERE slug = 'ocre-jaune';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:ocre-jaune:1')::uuid, id, 1, 'Usage', 'Un incontournable', 'Opaque et couvrant, excellent jaune de base. Donne des tons pierre, sable, paille très naturels.

Mélangé au Bleu de Prusse, il donne une gamme de verts naturels superbes.' FROM public.knowledge_sheet WHERE slug = 'ocre-jaune';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ocre-jaune' AND t.slug = 'ocre' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ocre-jaune' AND t.slug = 'jaune' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ocre-jaune' AND t.slug = 'naturel' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ocre-jaune' AND t.slug = 'opaque' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ocre-jaune' AND t.slug = 'ancien' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:outremer:0')::uuid, id, 0, 'Histoire', 'Du lapis-lazuli au synthétique', 'L''outremer véritable était extrait du lapis-lazuli d''Afghanistan. Au Moyen Âge, il était plus cher que l''or.

En 1826, le chimiste Guimet met au point l''outremer synthétique (PB29), chimiquement identique mais infiniment moins coûteux.' FROM public.knowledge_sheet WHERE slug = 'outremer';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:outremer:1')::uuid, id, 1, 'Usage', 'Le bleu universel', 'Plus chaud que le Bleu de Prusse, c''est le bleu le plus utilisé. Excellent pour les ciels, les ombres, les mélanges verts et violets.

Semi-transparent, il fonctionne aussi bien en glacis qu''en empâtement. Granulométrie fine idéale pour l''aquarelle.' FROM public.knowledge_sheet WHERE slug = 'outremer';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'outremer' AND t.slug = 'bleu' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'outremer' AND t.slug = 'chaud' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'outremer' AND t.slug = 'polyvalent' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'outremer' AND t.slug = 'synthetique' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'outremer' AND t.slug = 'base' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:huile-de-lin:0')::uuid, id, 0, 'Rôle', 'Liant et médium', 'L''huile de lin clarifiée sert de liant : elle suspend les pigments, facilite l''étalement et sèche par oxydation.

Plus on en ajoute, plus la peinture devient grasse et lente à sécher.' FROM public.knowledge_sheet WHERE slug = 'huile-de-lin';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:huile-de-lin:1')::uuid, id, 1, 'Pratique', 'Bonnes pratiques', 'Ajouter par petites quantités. Respecter la règle du « gras sur maigre » : chaque couche successive contient plus d''huile.

Trop d''huile provoque des craquelures à long terme.' FROM public.knowledge_sheet WHERE slug = 'huile-de-lin';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'huile-de-lin' AND t.slug = 'liant' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'huile-de-lin' AND t.slug = 'glacis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'huile-de-lin' AND t.slug = 'huile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'huile-de-lin' AND t.slug = 'sechage' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'huile-de-lin' AND t.slug = 'fluidite' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:essence-terebenthine:0')::uuid, id, 0, 'Rôle', 'Solvant et diluant', 'L''essence de térébenthine est un solvant végétal distillé à partir de la résine de pin. Elle fluidifie la peinture et accélère le séchage.

S''utilise principalement pour les premières couches maigres et le nettoyage des pinceaux.' FROM public.knowledge_sheet WHERE slug = 'essence-terebenthine';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:essence-terebenthine:1')::uuid, id, 1, 'Sécurité', 'Précautions essentielles', 'Toxique par inhalation et contact cutané. Toujours travailler dans un espace bien ventilé. Porter des gants.

Alternative : les essences minérales inodores (white spirit désaromatisé), moins agressives pour la santé.' FROM public.knowledge_sheet WHERE slug = 'essence-terebenthine';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'essence-terebenthine' AND t.slug = 'solvant' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'essence-terebenthine' AND t.slug = 'dilution' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'essence-terebenthine' AND t.slug = 'huile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'essence-terebenthine' AND t.slug = 'nettoyage' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'essence-terebenthine' AND t.slug = 'maigre' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:medium-a-peindre:0')::uuid, id, 0, 'Composition', 'Que contient un médium à peindre ?', 'Un médium classique combine huile de lin, résine (dammar ou alkyde) et essence. La résine apporte brillance et solidité.

Les médiums alkydes modernes accélèrent le séchage tout en conservant une belle transparence.' FROM public.knowledge_sheet WHERE slug = 'medium-a-peindre';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:medium-a-peindre:1')::uuid, id, 1, 'Usage', 'Quand l''utiliser ?', 'Ajouter progressivement pour respecter le « gras sur maigre ». Un bon médium améliore l''accroche entre les couches.' FROM public.knowledge_sheet WHERE slug = 'medium-a-peindre';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'medium-a-peindre' AND t.slug = 'medium' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'medium-a-peindre' AND t.slug = 'fluide' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'medium-a-peindre' AND t.slug = 'transparence' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'medium-a-peindre' AND t.slug = 'resine' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:vernis-final:0')::uuid, id, 0, 'Rôle', 'Pourquoi vernir ?', 'Le vernis final protège des poussières, des UV et de l''humidité. Il unifie le fini de surface (mat, satiné ou brillant).

Un tableau à l''huile doit sécher 6 à 12 mois avant d''être verni, pour permettre l''oxydation complète.' FROM public.knowledge_sheet WHERE slug = 'vernis-final';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:vernis-final:1')::uuid, id, 1, 'Application', 'Comment vernir', 'Appliquer en couche fine et régulière avec un pinceau large et doux. Environnement sans poussière.

Les vernis modernes à base de résine acrylique sont réversibles : on peut les retirer pour restauration.' FROM public.knowledge_sheet WHERE slug = 'vernis-final';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vernis-final' AND t.slug = 'vernis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vernis-final' AND t.slug = 'protection' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vernis-final' AND t.slug = 'finition' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vernis-final' AND t.slug = 'brillance' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'vernis-final' AND t.slug = 'uv' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:gesso-acrylique:0')::uuid, id, 0, 'Rôle', 'Pourquoi apprêter ?', 'Le gesso acrylique crée une barrière entre le support et la peinture. Il empêche l''huile de dégrader les fibres.

Il offre une surface blanche légèrement absorbante qui améliore l''accroche et la luminosité des couleurs.' FROM public.knowledge_sheet WHERE slug = 'gesso-acrylique';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:gesso-acrylique:1')::uuid, id, 1, 'Application', 'Poser le gesso', 'Appliquer 2 à 3 couches croisées (horizontal puis vertical). Poncer légèrement entre chaque couche.

Pour une surface ultra-lisse, poncer la dernière couche au papier 400. Pour garder du grain, passer un chiffon humide.' FROM public.knowledge_sheet WHERE slug = 'gesso-acrylique';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'gesso-acrylique' AND t.slug = 'appret' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'gesso-acrylique' AND t.slug = 'toile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'gesso-acrylique' AND t.slug = 'fond' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'gesso-acrylique' AND t.slug = 'preparation' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'gesso-acrylique' AND t.slug = 'blanc' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:imprimature:0')::uuid, id, 0, 'Principe', 'Valeur moyenne', 'L''imprimature est une couche de couleur diluée posée sur le gesso sec. Elle établit une valeur moyenne.

Les zones laissées visibles deviennent des demi-teintes. Les rehauts et ombres se posent par-dessus.' FROM public.knowledge_sheet WHERE slug = 'imprimature';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:imprimature:1')::uuid, id, 1, 'Pratique', 'Poser l''imprimature', 'Choisir une teinte selon l''ambiance : Terre de Sienne (chaud), gris neutre (froid), ocre (doré).

Essuyer les zones lumineuses avec un chiffon avant séchage pour guider la composition.' FROM public.knowledge_sheet WHERE slug = 'imprimature';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'imprimature' AND t.slug = 'fond' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'imprimature' AND t.slug = 'valeur' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'imprimature' AND t.slug = 'croquis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'imprimature' AND t.slug = 'ebauche' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'imprimature' AND t.slug = 'ton' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:toile-lin-vs-coton:0')::uuid, id, 0, 'Le lin', 'Noble et résistant', 'Fibre traditionnelle de la peinture à l''huile. Très résistant, supporte les empâtements lourds et les variations d''humidité.

Texture naturelle irrégulière qui donne du caractère. Prix élevé mais durée de vie exceptionnelle.' FROM public.knowledge_sheet WHERE slug = 'toile-lin-vs-coton';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:toile-lin-vs-coton:1')::uuid, id, 1, 'Le coton', 'Économique et polyvalent', 'Plus abordable, surface régulière idéale pour les débutants. Absorbe davantage, convient bien à l''acrylique.

Moins résistant sur la durée. Pour travaux destinés à durer, préférer un fort grammage (≥ 400 g/m²).' FROM public.knowledge_sheet WHERE slug = 'toile-lin-vs-coton';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toile-lin-vs-coton' AND t.slug = 'toile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toile-lin-vs-coton' AND t.slug = 'lin' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toile-lin-vs-coton' AND t.slug = 'coton' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toile-lin-vs-coton' AND t.slug = 'support' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toile-lin-vs-coton' AND t.slug = 'textile' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:papier-aquarelle:0')::uuid, id, 0, 'Grammage', 'L''épaisseur compte', 'Minimum 200 g/m². Le 300 g/m² est le standard professionnel. Au-delà pour techniques très humides.

En dessous de 200 g/m², le papier gondole et se déforme.' FROM public.knowledge_sheet WHERE slug = 'papier-aquarelle';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:papier-aquarelle:1')::uuid, id, 1, 'Grain', 'Finition de surface', 'Grain fin (hot press) : lisse, idéal pour les détails précis.

Grain torchon (cold press) : texturé, le plus polyvalent. Grain rugueux : effets expressifs granuleux.' FROM public.knowledge_sheet WHERE slug = 'papier-aquarelle';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'papier-aquarelle' AND t.slug = 'papier' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'papier-aquarelle' AND t.slug = 'aquarelle' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'papier-aquarelle' AND t.slug = 'grain' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'papier-aquarelle' AND t.slug = 'grammage' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'papier-aquarelle' AND t.slug = 'eau' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:toxicite-pigments:0')::uuid, id, 0, 'Pigments à risque', 'Les pigments toxiques', 'Blanc de plomb (PW1) : neurotoxique, interdit dans l''UE sauf restauration. Cadmiums (rouge PR108, jaune PY35) : cancérigènes par inhalation.

Cobalt (bleu PB28, turquoise PG50) : toxique par ingestion et inhalation.' FROM public.knowledge_sheet WHERE slug = 'toxicite-pigments';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:toxicite-pigments:1')::uuid, id, 1, 'Protection', 'Mesures de sécurité', 'Travailler dans un local ventilé. Porter des gants en nitrile. Ne pas manger, boire ou fumer en peignant.

Pour le ponçage : masque FFP2 minimum, aspiration à la source. Stocker les pigments hors de portée des enfants.' FROM public.knowledge_sheet WHERE slug = 'toxicite-pigments';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toxicite-pigments' AND t.slug = 'toxicite' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toxicite-pigments' AND t.slug = 'securite' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toxicite-pigments' AND t.slug = 'plomb' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toxicite-pigments' AND t.slug = 'cadmium' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'toxicite-pigments' AND t.slug = 'protection' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:ventilation-atelier:0')::uuid, id, 0, 'Enjeux', 'Pourquoi ventiler ?', 'Les solvants émettent des COV irritants. Un air insuffisamment renouvelé expose à des maux de tête et des pathologies respiratoires.' FROM public.knowledge_sheet WHERE slug = 'ventilation-atelier';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:ventilation-atelier:1')::uuid, id, 1, 'Solutions', 'Bien ventiler', 'Deux ouvertures opposées pour un courant d''air traversant. Ouvrir 15 min toutes les 2 heures.

En complément : extracteur d''air ou VMC. Pour ateliers pro : hotte aspirante au-dessus de la zone de travail.' FROM public.knowledge_sheet WHERE slug = 'ventilation-atelier';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ventilation-atelier' AND t.slug = 'ventilation' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ventilation-atelier' AND t.slug = 'atelier' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ventilation-atelier' AND t.slug = 'solvant' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ventilation-atelier' AND t.slug = 'air' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'ventilation-atelier' AND t.slug = 'sante' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:pinceaux:0')::uuid, id, 0, 'Formes', 'Quelle forme pour quel usage ?', 'Plat : couvrance rapide, bords nets. Rond pointu : détails et contours. Usé bombé (filbert) : formes organiques.

Éventail : effets de texture, fondus. Spalter : très large (5 à 15 cm), pour grands fonds et lavis.' FROM public.knowledge_sheet WHERE slug = 'pinceaux';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:pinceaux:1')::uuid, id, 1, 'Poils', 'Naturels ou synthétiques ?', 'Martre : nec plus ultra pour l''aquarelle, rétention d''eau et pointe parfaite. Soie de porc : ferme pour l''huile épaisse.

Synthétique : polyvalent, économique. Les fibres modernes imitent très bien la martre à moindre coût.' FROM public.knowledge_sheet WHERE slug = 'pinceaux';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:pinceaux:2')::uuid, id, 2, 'Entretien', 'Faire durer ses pinceaux', 'Nettoyer immédiatement après usage. Ne jamais laisser tremper dans le solvant (déforme la pointe).

Sécher à plat ou tête en bas. Les stocker debout, poils vers le haut.' FROM public.knowledge_sheet WHERE slug = 'pinceaux';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'pinceaux' AND t.slug = 'pinceau' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'pinceaux' AND t.slug = 'outil' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'pinceaux' AND t.slug = 'poil' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'pinceaux' AND t.slug = 'forme' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'pinceaux' AND t.slug = 'entretien' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:couteau-a-peindre:0')::uuid, id, 0, 'Formes', 'Les types de couteaux', 'Couteau pointe (losange) : le plus polyvalent. Couteau spatule : pour les grandes surfaces. Couteau palette : mélange des couleurs.

Les lames flexibles permettent des effets de courbure. Les lames rigides conviennent aux empâtements droits.' FROM public.knowledge_sheet WHERE slug = 'couteau-a-peindre';
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:couteau-a-peindre:1')::uuid, id, 1, 'Techniques', 'Peindre au couteau', 'Prendre la couleur sur le bout de la lame et l''étaler comme du beurre. Varier la pression pour moduler l''épaisseur.

Pour gratter (sgraffito), utiliser le bord de la lame sur une couche encore fraîche pour révéler la couleur sous-jacente.' FROM public.knowledge_sheet WHERE slug = 'couteau-a-peindre';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'couteau-a-peindre' AND t.slug = 'couteau' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'couteau-a-peindre' AND t.slug = 'outil' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'couteau-a-peindre' AND t.slug = 'texture' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'couteau-a-peindre' AND t.slug = 'impasto' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'couteau-a-peindre' AND t.slug = 'empatement' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body)
SELECT md5('yowpainter-demo-section:essai-pigment-local:0')::uuid, id, 0, 'Contenu', 'Protocole', 'Noter la transparence, la granulation et le comportement au séchage.' FROM public.knowledge_sheet WHERE slug = 'essai-pigment-local';
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'essai-pigment-local' AND t.slug = 'brouillon' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id)
SELECT s.id, t.id FROM public.knowledge_sheet s CROSS JOIN public.knowledge_tag t WHERE s.slug = 'essai-pigment-local' AND t.slug = 'test' ON CONFLICT DO NOTHING;

-- The old "Progressif" and "Rapide" roadmap levels map to BEGINNER in the backend enum.
INSERT INTO public.knowledge_roadmap (id, slug, title, summary, audience, duration_label, level, author_id, status, view_count, created_at, updated_at, submitted_at, published_at)
VALUES ('c0000000-0000-4000-8000-000000000001'::uuid, 'initiation-huile', 'Initiation à la peinture à l''huile', 'Un parcours pour apprendre le matériel, les couches et les temps de séchage.', 'Débutant curieux', '5 semaines', 'BEGINNER', 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, summary = EXCLUDED.summary, audience = EXCLUDED.audience, duration_label = EXCLUDED.duration_label, level = EXCLUDED.level, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_roadmap (id, slug, title, summary, audience, duration_label, level, author_id, status, view_count, created_at, updated_at, submitted_at, published_at)
VALUES ('c0000000-0000-4000-8000-000000000002'::uuid, 'fondations-acrylique', 'Fondations de l''acrylique', 'Comprendre les textures, les médiums et la construction des masses colorées.', 'Créatif polyvalent', '3 semaines', 'BEGINNER', 'f0000000-0000-4000-8000-000000000007'::uuid, 'REVIEW', 0, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, '2025-05-01 09:00:00.000'::timestamp, NULL)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, summary = EXCLUDED.summary, audience = EXCLUDED.audience, duration_label = EXCLUDED.duration_label, level = EXCLUDED.level, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_roadmap (id, slug, title, summary, audience, duration_label, level, author_id, status, view_count, created_at, updated_at, submitted_at, published_at)
VALUES ('c0000000-0000-4000-8000-000000000003'::uuid, 'maitrise-pigments', 'Maîtrise des pigments', 'Parcours colorimétrique pour comprendre les pigments : opacité, transparence, mélanges et sécurité.', 'Peintre intermédiaire', '4 semaines', 'BEGINNER', 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, summary = EXCLUDED.summary, audience = EXCLUDED.audience, duration_label = EXCLUDED.duration_label, level = EXCLUDED.level, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_roadmap (id, slug, title, summary, audience, duration_label, level, author_id, status, view_count, created_at, updated_at, submitted_at, published_at)
VALUES ('c0000000-0000-4000-8000-000000000004'::uuid, 'techniques-glacis', 'Techniques de glacis avancées', 'Perfectionner l''art du glacis : transparence, superposition et profondeur optique.', 'Peintre confirmé', '6 semaines', 'ADVANCED', 'f0000000-0000-4000-8000-000000000007'::uuid, 'PUBLISHED', 0, '2025-05-01 09:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, '2025-05-01 09:00:00.000'::timestamp)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, summary = EXCLUDED.summary, audience = EXCLUDED.audience, duration_label = EXCLUDED.duration_label, level = EXCLUDED.level, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
INSERT INTO public.knowledge_roadmap (id, slug, title, summary, audience, duration_label, level, author_id, status, view_count, created_at, updated_at, submitted_at, published_at)
VALUES ('c0000000-0000-4000-8000-000000000005'::uuid, 'aquarelle-debutant-brouillon', 'Aquarelle débutant', 'Parcours en cours de rédaction pour découvrir l’aquarelle pas à pas.', 'Débutant', '6 semaines', 'BEGINNER', 'f0000000-0000-4000-8000-000000000007'::uuid, 'DRAFT', 0, '2025-06-04 11:00:00.000'::timestamp, '2025-06-07 10:00:00.000'::timestamp, NULL, NULL)
ON CONFLICT (slug) DO UPDATE SET title = EXCLUDED.title, summary = EXCLUDED.summary, audience = EXCLUDED.audience, duration_label = EXCLUDED.duration_label, level = EXCLUDED.level, author_id = EXCLUDED.author_id, status = EXCLUDED.status, view_count = 0, updated_at = EXCLUDED.updated_at, submitted_at = EXCLUDED.submitted_at, published_at = EXCLUDED.published_at;
DELETE FROM public.knowledge_roadmap_step_sheet
WHERE step_id IN (
  SELECT id FROM public.knowledge_roadmap_step
  WHERE roadmap_id IN (
    SELECT id FROM public.knowledge_roadmap
    WHERE slug IN ('initiation-huile', 'fondations-acrylique', 'maitrise-pigments', 'techniques-glacis', 'aquarelle-debutant-brouillon')
  )
);
DELETE FROM public.knowledge_roadmap_step
WHERE roadmap_id IN (
  SELECT id FROM public.knowledge_roadmap
  WHERE slug IN ('initiation-huile', 'fondations-acrylique', 'maitrise-pigments', 'techniques-glacis', 'aquarelle-debutant-brouillon')
);

INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000001'::uuid, id, 0, 'Matériel et sécurité', 'Découvrir les outils essentiels, les solvants et les règles de base de l''atelier.' FROM public.knowledge_roadmap WHERE slug = 'initiation-huile';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000001'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'pinceaux' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000001'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'ventilation-atelier' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000001'::uuid, id, 2 FROM public.knowledge_sheet WHERE slug = 'toxicite-pigments' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000002'::uuid, id, 1, 'Préparer le support', 'Gesso, ponçage et imprimature pour un fond prêt.' FROM public.knowledge_roadmap WHERE slug = 'initiation-huile';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000002'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'gesso-acrylique' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000002'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'imprimature' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000003'::uuid, id, 2, 'Couleurs et valeurs', 'Construire un tableau avec palette limitée.' FROM public.knowledge_roadmap WHERE slug = 'initiation-huile';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000003'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'blanc-titane' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000003'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'ocre-jaune' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000003'::uuid, id, 2 FROM public.knowledge_sheet WHERE slug = 'terre-sienne' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000003'::uuid, id, 3 FROM public.knowledge_sheet WHERE slug = 'imprimature' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000004'::uuid, id, 3, 'Glacis et empâtements', 'Maîtriser les couches transparentes et les médiums.' FROM public.knowledge_roadmap WHERE slug = 'initiation-huile';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000004'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'glacis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000004'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'huile-de-lin' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000004'::uuid, id, 2 FROM public.knowledge_sheet WHERE slug = 'impasto' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000004'::uuid, id, 3 FROM public.knowledge_sheet WHERE slug = 'medium-a-peindre' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000005'::uuid, id, 0, 'Supports et apprêts', 'Choisir et préparer le support adapté.' FROM public.knowledge_roadmap WHERE slug = 'fondations-acrylique';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000005'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'gesso-acrylique' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000005'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'toile-lin-vs-coton' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000006'::uuid, id, 1, 'Gestes et séchage', 'Adapter les gestes à la sécheresse rapide.' FROM public.knowledge_roadmap WHERE slug = 'fondations-acrylique';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000006'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'alla-prima' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000006'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'imprimature' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000007'::uuid, id, 2, 'Effets de matière', 'Textures, empâtements et médiums.' FROM public.knowledge_roadmap WHERE slug = 'fondations-acrylique';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000007'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'impasto' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000007'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'blanc-titane' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000007'::uuid, id, 2 FROM public.knowledge_sheet WHERE slug = 'couteau-a-peindre' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000008'::uuid, id, 3, 'Vernis et finitions', 'Protéger et unifier la surface.' FROM public.knowledge_roadmap WHERE slug = 'fondations-acrylique';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000008'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'vernis-final' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000009'::uuid, id, 0, 'Les bases : blanc et terres', 'Commencer avec les pigments les plus fondamentaux.' FROM public.knowledge_roadmap WHERE slug = 'maitrise-pigments';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000009'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'blanc-titane' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000009'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'ocre-jaune' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000009'::uuid, id, 2 FROM public.knowledge_sheet WHERE slug = 'terre-sienne' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000010'::uuid, id, 1, 'Les bleus', 'Explorer la gamme des bleus.' FROM public.knowledge_roadmap WHERE slug = 'maitrise-pigments';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000010'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000010'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'outremer' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000011'::uuid, id, 2, 'Les rouges et jaunes', 'Compléter la palette.' FROM public.knowledge_roadmap WHERE slug = 'maitrise-pigments';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000011'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'jaune-naples' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000011'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'alizarine' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000012'::uuid, id, 3, 'Sécurité pigmentaire', 'Connaître les risques et se protéger.' FROM public.knowledge_roadmap WHERE slug = 'maitrise-pigments';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000012'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'toxicite-pigments' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000012'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'ventilation-atelier' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000013'::uuid, id, 0, 'Principe du glacis', 'Comprendre la physique de la transparence.' FROM public.knowledge_roadmap WHERE slug = 'techniques-glacis';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000013'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'glacis' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000013'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'huile-de-lin' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000013'::uuid, id, 2 FROM public.knowledge_sheet WHERE slug = 'medium-a-peindre' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000014'::uuid, id, 1, 'Grisaille préparatoire', 'Établir les valeurs en monochrome.' FROM public.knowledge_roadmap WHERE slug = 'techniques-glacis';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000014'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'grisaille' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000014'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'imprimature' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000015'::uuid, id, 2, 'Superposition des couleurs', 'Jouer avec les pigments transparents.' FROM public.knowledge_roadmap WHERE slug = 'techniques-glacis';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000015'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'alizarine' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000015'::uuid, id, 1 FROM public.knowledge_sheet WHERE slug = 'bleu-de-prusse' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000015'::uuid, id, 2 FROM public.knowledge_sheet WHERE slug = 'vert-emeraude' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000016'::uuid, id, 3, 'Finition et vernis', 'Protéger l''œuvre et sublimer les glacis.' FROM public.knowledge_roadmap WHERE slug = 'techniques-glacis';
INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position)
SELECT 'e0000000-0000-4000-8000-000000000016'::uuid, id, 0 FROM public.knowledge_sheet WHERE slug = 'vernis-final' ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000017'::uuid, id, 0, 'Le matériel essentiel', 'Papier, pinceaux et premières couleurs.' FROM public.knowledge_roadmap WHERE slug = 'aquarelle-debutant-brouillon';
INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description)
SELECT 'e0000000-0000-4000-8000-000000000018'::uuid, id, 1, 'Contrôler l’eau', 'Lavis, réserve et séchage.' FROM public.knowledge_roadmap WHERE slug = 'aquarelle-debutant-brouillon';

INSERT INTO public.knowledge_question (id, question_text, author_name, sheet_id, created_at)
VALUES ('d0000000-0000-4000-8000-000000000001'::uuid, 'Comment réussir à faire un glacis bien régulier à la peinture à l''huile ?', 'Léonard', (SELECT id FROM public.knowledge_sheet WHERE slug = 'glacis'), '2025-06-01 14:20:00.000'::timestamp)
ON CONFLICT (id) DO UPDATE SET question_text = EXCLUDED.question_text, author_name = EXCLUDED.author_name, sheet_id = EXCLUDED.sheet_id, roadmap_id = NULL, created_at = EXCLUDED.created_at;
INSERT INTO public.knowledge_question (id, question_text, author_name, sheet_id, created_at)
VALUES ('d0000000-0000-4000-8000-000000000002'::uuid, 'Quel blanc choisir pour une sous-couche très couvrante ?', 'Alice M.', NULL, '2025-06-06 12:00:00.000'::timestamp)
ON CONFLICT (id) DO UPDATE SET question_text = EXCLUDED.question_text, author_name = EXCLUDED.author_name, sheet_id = EXCLUDED.sheet_id, roadmap_id = NULL, created_at = EXCLUDED.created_at;
INSERT INTO public.knowledge_question (id, question_text, author_name, sheet_id, created_at)
VALUES ('d0000000-0000-4000-8000-000000000003'::uuid, 'Est-ce qu''on peut mélanger de la gouache et de l''acrylique sur une même toile ?', 'Julien', NULL, '2025-06-07 08:30:00.000'::timestamp)
ON CONFLICT (id) DO UPDATE SET question_text = EXCLUDED.question_text, author_name = EXCLUDED.author_name, sheet_id = EXCLUDED.sheet_id, roadmap_id = NULL, created_at = EXCLUDED.created_at;

COMMIT;
