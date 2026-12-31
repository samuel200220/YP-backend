#!/usr/bin/env python3
"""Charge du contenu de demonstration local (fiches, roadmaps, boutique, oeuvres, soirees, actualites).

Prerequis : la plateforme est lancee (bash scripts/demarrer.sh) et le seed de base a ete applique.
    python3 scripts/seed-contenu.py
Relancable : ce qui existe deja n'est pas recree.
"""
import io
import json
import math
import random
import subprocess
import sys
import urllib.error
import urllib.request
import uuid
from datetime import datetime, timedelta, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "scripts" / "contenu"))
from fiches import FICHES, ROADMAPS  # noqa: E402
from roadmaps_reelles import ROADMAPS_REELLES  # noqa: E402

ROADMAPS = ROADMAPS + ROADMAPS_REELLES

BACKEND = "http://localhost:8090"
PAINTERS = {"claire": "claire-lescure@yowpainter.test", "leonard": "leonard-de-vinci@yowpainter.test"}
PAINTER_PASSWORD = "PainterLocal123!"
BUYER = ("collectionneur@yowpainter.test", "CollecLocal123!")


# ---------------------------------------------------------------- base de donnees
def lit(value):
    return "NULL" if value is None else "'" + str(value).replace("'", "''") + "'"


def uid(*parts):
    return lit(uuid.uuid5(uuid.NAMESPACE_URL, "yowpainter:" + ":".join(map(str, parts))))


def author(slug):
    return f"(SELECT id FROM public.artist WHERE slug = {lit(slug)})"


def knowledge_sql():
    sql = ["BEGIN;"]
    for i, (slug, title, question, summary, cat, level, tool, painter, tags, sections) in enumerate(FICHES):
        words = sum(len(body.split()) for _, body in sections)
        when = f"now() - interval '{len(FICHES) - i} days'"
        sql.append(
            "INSERT INTO public.knowledge_sheet (id, slug, title, question, summary, tool, reading_time_minutes, level, "
            "category_id, author_id, status, view_count, created_at, updated_at, submitted_at, published_at) VALUES ("
            f"{uid('fiche', slug)}, {lit(slug)}, {lit(title)}, {lit(question)}, {lit(summary)}, {lit(tool)}, "
            f"{max(2, words // 40)}, {lit(level)}, (SELECT id FROM public.knowledge_category WHERE slug = {lit(cat)}), "
            f"{author(painter)}, 'PUBLISHED', 0, {when}, {when}, {when}, {when}) ON CONFLICT (slug) DO NOTHING;")
        for pos, (heading, body) in enumerate(sections):
            sql.append(
                "INSERT INTO public.knowledge_sheet_section (id, sheet_id, position, label, title, body) "
                f"SELECT {uid('section', slug, pos)}, id, {pos}, {lit(heading)}, {lit(heading)}, {lit(body)} "
                f"FROM public.knowledge_sheet WHERE id = {uid('fiche', slug)} ON CONFLICT DO NOTHING;")
        for tag in tags.split(","):
            sql.append(
                "INSERT INTO public.knowledge_sheet_tag (sheet_id, tag_id) SELECT s.id, t.id FROM public.knowledge_sheet s, "
                f"public.knowledge_tag t WHERE s.id = {uid('fiche', slug)} AND t.slug = {lit(tag)} ON CONFLICT DO NOTHING;")
    for i, (slug, title, summary, audience, duration, level, cat, painter, steps) in enumerate(ROADMAPS):
        when = f"now() - interval '{len(ROADMAPS) - i} hours'"
        sql.append(
            "INSERT INTO public.knowledge_roadmap (id, slug, title, summary, audience, duration_label, level, category_id, "
            "author_id, status, view_count, created_at, updated_at, submitted_at, published_at) VALUES ("
            f"{uid('roadmap', slug)}, {lit(slug)}, {lit(title)}, {lit(summary)}, {lit(audience)}, {lit(duration)}, {lit(level)}, "
            f"(SELECT id FROM public.knowledge_category WHERE slug = {lit(cat)}), {author(painter)}, 'PUBLISHED', 0, "
            f"{when}, {when}, {when}, {when}) ON CONFLICT (slug) DO NOTHING;")
        for pos, (step, description, sheets) in enumerate(steps, 1):
            step_id = uid("etape", slug, pos)
            sql.append(
                "INSERT INTO public.knowledge_roadmap_step (id, roadmap_id, position, title, description) "
                f"SELECT {step_id}, id, {pos}, {lit(step)}, {lit(description)} FROM public.knowledge_roadmap "
                f"WHERE id = {uid('roadmap', slug)} ON CONFLICT DO NOTHING;")
            for n, sheet in enumerate(sheets):
                sql.append(
                    "INSERT INTO public.knowledge_roadmap_step_sheet (step_id, sheet_id, position) SELECT st.id, s.id, "
                    f"{n} FROM public.knowledge_roadmap_step st, public.knowledge_sheet s WHERE st.id = {step_id} "
                    f"AND s.slug = {lit(sheet)} ON CONFLICT DO NOTHING;")
    sql.append("COMMIT;")
    return "\n".join(sql)


def psql(sql):
    subprocess.run(["docker", "exec", "-i", "yowpainter_postgres", "sh", "-c",
                    'psql -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'], input=sql, text=True, check=True)


# ---------------------------------------------------------------- API
def call(method, path, body=None, token=None, raw=None, content_type="application/json"):
    headers = {"Content-Type": content_type}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    data = raw if raw is not None else (json.dumps(body).encode() if body is not None else None)
    request = urllib.request.Request(BACKEND + path, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=90) as response:
            payload = response.read()
            return json.loads(payload) if payload else None
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"{method} {path} -> {error.code} {error.read()[:300].decode(errors='replace')}")


def login(email, password):
    return call("POST", "/api/auth/login", {"email": email, "password": password})["accessToken"]


def painting(seed, palette):
    """Image originale generee (paysage abstrait) : aucune oeuvre existante n'est reprise."""
    from PIL import Image, ImageDraw, ImageFilter
    rng = random.Random(seed)
    w, h = 960, 720
    image = Image.new("RGB", (w, h), palette[0])
    draw = ImageDraw.Draw(image)
    for band, color in enumerate(palette[1:], 1):
        base = h * (0.25 + 0.16 * band)
        phase = rng.random() * 6
        points = [(x, base + 45 * math.sin(x / (90 + 20 * band) + phase) + rng.randint(-8, 8)) for x in range(0, w + 1, 24)]
        draw.polygon(points + [(w, h), (0, h)], fill=color)
    for _ in range(1400):
        x, y = rng.randrange(w), rng.randrange(h)
        r, g, b = image.getpixel((x, y))
        shade = rng.randint(-28, 28)
        draw.line([(x, y), (x + rng.randint(8, 34), y + rng.randint(-7, 7))],
                  fill=tuple(max(0, min(255, c + shade)) for c in (r, g, b)), width=rng.randint(3, 9))
    out = io.BytesIO()
    image.filter(ImageFilter.SMOOTH).save(out, "JPEG", quality=85)
    return out.getvalue()


def upload(token, name, data):
    boundary = uuid.uuid4().hex
    body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{name}.jpg\"\r\n"
            "Content-Type: image/jpeg\r\n\r\n").encode() + data + f"\r\n--{boundary}--\r\n".encode()
    result = call("POST", "/api/artworks/images/upload", token=token, raw=body,
                  content_type=f"multipart/form-data; boundary={boundary}")
    return result.get("imageUrl") or result.get("url") or result.get("fileUrl")


PALETTES = [["#f2d7a6", "#e08a4f", "#9d4b35", "#3f2c22"], ["#cfe3ee", "#7aa7c7", "#3d6b8e", "#1e3a52"],
            ["#efe9d8", "#a9bf8b", "#5f7f52", "#2f4630"], ["#f6dfe0", "#cf7f8c", "#8a3f5c", "#3a1f3a"]]

# (titre, description, technique, style, dimensions, prix en XAF)
ARTWORKS = {
    "claire": [("Collines au soir", "Paysage aux terres chaudes.", "OIL", "LANDSCAPE", "60 x 45 cm", 85000),
               ("Brume sur le Rhône", "Plans bleutés en perspective atmosphérique.", "ACRYLIC", "LANDSCAPE", "50 x 40 cm", 65000),
               ("Jardin d'été", "Touches vertes et lumière douce.", "OIL", "IMPRESSIONISM", "80 x 60 cm", 120000),
               ("Crépuscule rose", "Variations de rouges et de violets.", "GOUACHE", "ABSTRACT", "40 x 30 cm", 45000)],
    "leonard": [("Vallée toscane", "Lointains adoucis, inspirés du sfumato.", "OIL", "LANDSCAPE", "70 x 50 cm", 150000),
                ("Étude d'eau", "Recherche sur les mouvements de l'eau.", "WATERCOLOR", "CONTEMPORARY", "40 x 30 cm", 55000),
                ("Terres d'ombre", "Camaïeu de bruns et clair-obscur.", "OIL", "ABSTRACT", "60 x 60 cm", 98000),
                ("Matin sur l'Arno", "Lumière pâle sur les collines.", "ACRYLIC", "LANDSCAPE", "55 x 38 cm", 72000)],
}

# (nom, description, prix en XAF, stock)
PRODUCTS = {
    "claire": [("Reproduction « Collines au soir »", "Tirage sur papier 300 g/m², format A3.", 12000, 25),
               ("Carnet de croquis relié", "Papier à dessin 160 g/m², 80 feuilles.", 6500, 30),
               ("Lot de 6 cartes d'art", "Cartes illustrées avec enveloppes.", 4000, 40)],
    "leonard": [("Reproduction « Vallée toscane »", "Tirage d'art numéroté, format A2.", 22000, 10),
                ("Kit d'initiation au fusain", "Fusains, gomme mie de pain et papier à grain.", 9500, 20),
                ("Affiche « Étude d'eau »", "Affiche 50 x 70 cm.", 8000, 15)],
}

# (nom, description, type, dans n jours, duree h, lieu, latitude, longitude, places, prix XAF)
EVENTS = {
    "claire": [("Vernissage « Lumières du soir »", "Soirée d'ouverture de l'exposition en présence de l'artiste.", "EXHIBITION", 10, 3, "Galerie des Terreaux, Lyon", 45.7676, 4.8344, 60, 0),
               ("Atelier : initiation au glacis", "Découvrir les couches transparentes à l'huile.", "WORKSHOP", 24, 3, "Atelier Croix-Rousse, Lyon", 45.7740, 4.8320, 12, 15000),
               ("Rencontre collectionneurs", "Échange autour des œuvres récentes.", "MEETUP", 38, 2, "Presqu'île, Lyon", 45.7600, 4.8340, 30, 0)],
    "leonard": [("Soirée d'exposition « Maîtres et matière »", "Exposition nocturne avec visite commentée.", "EXHIBITION", 17, 4, "Espace Renaissance, Paris", 48.8566, 2.3522, 80, 5000),
                ("Vente aux enchères privée", "Présentation et enchères d'œuvres originales.", "AUCTION", 45, 3, "Hôtel des arts, Paris", 48.8722, 2.3400, 40, 10000),
                ("Carnets ouverts", "Présentation d'études et de croquis préparatoires.", "EXHIBITION", 59, 3, "Galerie du Marais, Paris", 48.8590, 2.3620, 50, 0)],
}

NEWS = {
    "claire": [("Nouvelle série en cours", "Je travaille sur une série de paysages du soir, peints en couches fines."),
               ("Coulisses de l'atelier", "Aujourd'hui : préparation des toiles au gesso et imprimature ocre.")],
    "leonard": [("Étudier l'eau", "Quelques études de courants avant la prochaine toile."),
                ("Exposition à venir", "Rendez-vous à la soirée « Maîtres et matière » pour découvrir les nouvelles œuvres.")],
}


def seed_painter(key):
    token = login(PAINTERS[key], PAINTER_PASSWORD)
    have_artworks = {a["title"]: a for a in call("GET", "/api/artworks/me", token=token)}
    images = {}
    for index, (title, description, technique, style, size, _price) in enumerate(ARTWORKS[key]):
        if title in have_artworks:
            images[index] = (have_artworks[title].get("imageUrls") or [None])[0]
            continue
        images[index] = upload(token, f"oeuvre-{key}-{index}", painting(f"{key}-{index}", PALETTES[index % 4]))
        artwork = call("POST", "/api/artworks", token=token, body={
            "title": title, "description": description, "technique": technique, "style": style,
            "dimensions": size, "tags": ["original", "atelier"], "imageUrls": [images[index]]})
        call("PATCH", f"/api/artworks/{artwork['id']}/status?status=PUBLISHED", token=token)

    artworks = {a["title"]: a for a in call("GET", "/api/artworks/me", token=token)}
    inventory = {p["name"] for p in call("GET", "/api/shop/inventory", token=token)}
    originals = [(f"Original « {t} »", d, price, 1, artworks[t]["id"]) for t, d, *_, price in ARTWORKS[key][:2]]
    others = [(n, d, price, stock, None) for n, d, price, stock in PRODUCTS[key]]
    for name, description, price, stock, artwork_id in originals + others:
        if name not in inventory:
            call("POST", "/api/shop/products", token=token, body={
                "artworkId": artwork_id, "name": name, "description": description, "price": price, "stockQuantity": stock})

    events = {e["name"] for e in call("GET", "/api/events/me", token=token)}
    for index, (name, description, kind, days, hours, place, lat, lon, seats, price) in enumerate(EVENTS[key]):
        if name in events:
            continue
        start = (datetime.now(timezone.utc) + timedelta(days=days)).replace(hour=17, minute=0, second=0, microsecond=0)
        call("POST", "/api/events", token=token, body={
            "name": name, "description": description, "type": kind, "posterUrl": images.get(index % 4),
            "startDateTime": start.isoformat(), "endDateTime": (start + timedelta(hours=hours)).isoformat(),
            "location": place, "latitude": lat, "longitude": lon, "maxCapacity": seats, "ticketPrice": price})

    news = {n.get("title") for n in call("GET", "/api/news/me", token=token)}
    for index, (title, comment) in enumerate(NEWS[key]):
        if title not in news:
            call("POST", "/api/news", token=token, body={
                "title": title, "comment": comment, "mediaType": "IMAGE", "imageUrl": images.get(index)})
    print(f"  {PAINTERS[key]} : oeuvres, articles, soirees et actualites prets")


def seed_buyer():
    email, password = BUYER
    try:
        login(email, password)
    except RuntimeError:
        call("POST", "/api/auth/register", {"firstName": "Camille", "lastName": "Collectionneur", "email": email,
                                            "password": password, "role": "ROLE_BUYER"})
    print(f"  collectionneur : {email} / {password}")


if __name__ == "__main__":
    print("1/2 Fiches et roadmaps...")
    psql(knowledge_sql())
    print("2/2 Boutique, oeuvres, soirees, actualites...")
    for painter in PAINTERS:
        seed_painter(painter)
    seed_buyer()
