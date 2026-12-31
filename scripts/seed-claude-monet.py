#!/usr/bin/env python3
"""Cree le contenu du compte de demonstration Claude Monet : 2 fiches, 1 roadmap, 2 articles de boutique.

Prerequis : la plateforme est lancee (bash scripts/demarrer.sh) et le compte claude-monet est actif.
    python3 scripts/seed-claude-monet.py
Relancable : ce qui existe deja (meme titre) n'est pas recree.
Les textes sont originaux ; les deux oeuvres qui illustrent les articles sont des images generees.
"""
import importlib.util
from pathlib import Path

ROOT = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("seed", ROOT / "seed-contenu.py")
seed = importlib.util.module_from_spec(spec)
spec.loader.exec_module(seed)
call = seed.call

EMAIL, PASSWORD = "claude-monet@yowpainter.test", "PainterLocal123!"

FICHES = [
    {
        "title": "Peindre la lumière par touches fragmentées",
        "question": "Comment rendre la lumière d'un paysage avec des touches de couleur plutôt qu'avec des contours ?",
        "summary": "Les impressionnistes posent des touches courtes de couleur presque pure côte à côte, et laissent l'œil les "
                   "mélanger. Cette fiche explique comment organiser ces touches, pourquoi éviter le noir pour les ombres et "
                   "comment peindre vite pour garder une même lumière.",
        "tool": "Huile", "minutes": 9, "level": "INTERMEDIATE", "category": "peinture",
        "tags": ["impressionnisme", "lumière", "touche", "plein air", "ombres colorées"],
        "sections": [
            {"label": "Principe", "title": "Des touches plutôt que des contours", "paragraphs": [
                "Au lieu de dessiner une forme puis de la remplir, on construit l'image avec des touches courtes, posées côte à côte. "
                "De près, ce sont des taches de couleur ; à distance, l'œil les fond et reconstitue la lumière.",
                "Gardez des couleurs franches : un vert, un jaune et un bleu posés l'un contre l'autre vibrent davantage qu'un vert déjà mélangé sur la palette."]},
            {"label": "Méthode", "title": "Les ombres ont une couleur", "paragraphs": [
                "Une ombre n'est pas un noir : elle reflète le ciel et les objets voisins. Dans un paysage ensoleillé, essayez un bleu "
                "légèrement violacé, plus froid que la zone éclairée.",
                "Placez la touche la plus claire et la plus chaude en dernier, là où la lumière frappe : elle donne l'échelle de tout le reste."]},
            {"label": "Rythme", "title": "Peindre vite, d'un seul temps", "paragraphs": [
                "La lumière change en une heure. Posez la masse générale en premier, puis affinez toute la toile en même temps plutôt qu'un coin après l'autre.",
                "Notez l'heure sur votre étude : elle vous aidera à retrouver la même lumière le lendemain."]},
        ],
        "exercise": {"kind": "MIX", "title": "Une ombre colorée",
                     "instructions": "Mélangez beaucoup de bleu outremer avec un peu d'alizarine cramoisie.\n"
                                     "Ajoutez du blanc pour obtenir un violet-bleu clair.\n"
                                     "Comparez-le à un gris sans couleur : lequel semble le plus vivant ?",
                     "colors": ["Bleu outremer", "Alizarine cramoisie", "Blanc de titane"], "minItems": 0},
    },
    {
        "title": "Peindre l'eau et ses reflets",
        "question": "Comment peindre un plan d'eau calme avec ses reflets sans qu'il paraisse plat ?",
        "summary": "L'eau n'a pas de couleur propre : elle renvoie le ciel, les rives et les plantes. Cette fiche montre comment "
                   "placer les reflets, ce qui varie avec la profondeur et comment faire exister la surface avec quelques touches horizontales.",
        "tool": "Huile ou acrylique", "minutes": 8, "level": "BEGINNER", "category": "peinture",
        "tags": ["eau", "reflets", "paysage", "nénuphars", "composition"],
        "sections": [
            {"label": "Observer", "title": "L'eau reflète, elle ne se peint pas", "paragraphs": [
                "Regardez d'abord ce que l'eau renvoie : le ciel au centre, les arbres ou les nénuphars sur les bords. Peignez ces couleurs, "
                "pas « du bleu » par habitude.",
                "Le reflet est une version un peu plus sombre et plus adoucie de l'objet réel, et il est renversé."]},
            {"label": "Construire", "title": "La surface par touches horizontales", "paragraphs": [
                "Posez le fond du ciel reflété avec une couche mince, puis ajoutez des touches larges et horizontales. "
                "Elles disent que la surface est plane.",
                "Une ride légère ou un nénuphar interrompt le reflet : ces petites coupures donnent le plan d'eau en perspective."]},
            {"label": "Composer", "title": "Sans horizon, l'image respire", "paragraphs": [
                "Cadrer l'eau seule, sans ligne d'horizon, donne une image enveloppante. Elle demande un équilibre de valeurs, "
                "puisque l'œil n'a plus de repère fixe.",
                "Gardez un nombre de touches très claires limité : elles guident le regard sur la surface."]},
        ],
        "exercise": {"kind": "DRAWING", "title": "Un reflet de nénuphars",
                     "instructions": "Tracez un bord de bassin avec deux ou trois feuilles.\n"
                                     "Peignez le reflet du ciel en touches horizontales.\n"
                                     "Ajoutez le reflet renversé d'une feuille, un peu plus sombre.",
                     "colors": ["Bleu outremer", "Vert émeraude", "Blanc de titane"], "minItems": 0},
    },
]

ROADMAP = {
    "title": "Peindre la lumière comme les impressionnistes",
    "summary": "Un parcours en quatre étapes pour passer du regard à la touche : repérer les valeurs, colorer les ombres, "
               "peindre l'eau et ses reflets, puis travailler un même motif à différentes heures.",
    "audience": "Peintres qui souhaitent travailler en plein air", "durationLabel": "4 semaines", "level": "INTERMEDIATE",
    "category": "peinture",
    "steps": [
        ("Voir les valeurs", "Avant la couleur, repérer ce qui est clair et ce qui est sombre.", ["echelle-de-valeurs", "croquis-preparatoire"]),
        ("La touche et l'ombre colorée", "Poser des touches franches et donner une couleur aux ombres.",
         ["__fiche0__", "couleurs-complementaires"]),
        ("L'eau et les reflets", "Peindre un plan d'eau sans le figer.", ["__fiche1__", "perspective-atmospherique"]),
        ("Un motif, plusieurs heures", "Revenir sur un même sujet à des moments différents pour comprendre la lumière.", []),
    ],
}

ARTWORKS = [
    ("Brume sur le bassin", "Étude de lumière du matin sur l'eau, en touches horizontales.", "OIL", "IMPRESSIONISM", "60 x 45 cm", 0),
    ("Reflets du soir", "Ciel rosé renversé dans l'eau calme.", "OIL", "IMPRESSIONISM", "50 x 40 cm", 1),
]

PRODUCTS = [
    ("Original « Brume sur le bassin »", "Huile sur toile originale, 60 x 45 cm, signée au dos.", 140000, 1, 0),
    ("Reproduction « Reflets du soir »", "Tirage d'art sur papier 300 g/m², format A3, numéroté.", 14000, 20, 1),
]


def main():
    token = seed.login(EMAIL, PASSWORD)
    categories = {c["slug"]: c["id"] for c in call("GET", "/api/public/knowledge/categories")}

    # ---- fiches
    mine = {s["title"]: s for s in call("GET", "/api/knowledge/sheets/me", token=token)}
    sheet_ids = []
    for fiche in FICHES:
        existing = mine.get(fiche["title"])
        if existing:
            sheet_ids.append(existing["id"])
            continue
        created = call("POST", "/api/knowledge/sheets", token=token, body={
            "title": fiche["title"], "question": fiche["question"], "summary": fiche["summary"], "tool": fiche["tool"],
            "readingTimeMinutes": fiche["minutes"], "level": fiche["level"], "categoryId": categories[fiche["category"]],
            "tags": fiche["tags"], "sections": fiche["sections"], "exercise": fiche["exercise"]})
        call("POST", f"/api/knowledge/sheets/{created['id']}/submit", token=token)
        sheet_ids.append(created["id"])
        print("  fiche :", fiche["title"])

    # ---- roadmap
    roadmaps = {r["title"] for r in call("GET", "/api/knowledge/roadmaps/me", token=token)}
    if ROADMAP["title"] not in roadmaps:
        def sheet_id(ref):
            if ref.startswith("__fiche"):
                return sheet_ids[int(ref[7:-2])]
            return call("GET", f"/api/public/knowledge/sheets/{ref}?countView=false")["id"]
        body = {k: ROADMAP[k] for k in ("title", "summary", "audience", "durationLabel", "level")}
        body["categoryId"] = categories[ROADMAP["category"]]
        body["steps"] = [{"title": t, "description": d, "sheetIds": [sheet_id(r) for r in refs]}
                         for t, d, refs in ROADMAP["steps"]]
        created = call("POST", "/api/knowledge/roadmaps", token=token, body=body)
        call("POST", f"/api/knowledge/roadmaps/{created['id']}/submit", token=token)
        print("  roadmap :", ROADMAP["title"])

    # ---- oeuvres (images generees) puis articles de boutique
    have = {a["title"]: a for a in call("GET", "/api/artworks/me", token=token)}
    artwork_ids = []
    for index, (title, description, technique, style, size, palette) in enumerate(ARTWORKS):
        if title in have:
            artwork_ids.append(have[title]["id"])
            continue
        url = seed.upload(token, f"oeuvre-monet-{index}", seed.painting(f"monet-{index}", seed.PALETTES[(index + 1) % 4]))
        artwork = call("POST", "/api/artworks", token=token, body={
            "title": title, "description": description, "technique": technique, "style": style,
            "dimensions": size, "tags": ["original", "lumière"], "imageUrls": [url]})
        call("PATCH", f"/api/artworks/{artwork['id']}/status?status=PUBLISHED", token=token)
        artwork_ids.append(artwork["id"])
        print("  oeuvre :", title)

    inventory = {p["name"] for p in call("GET", "/api/shop/inventory", token=token)}
    for name, description, price, stock, artwork_index in PRODUCTS:
        if name not in inventory:
            call("POST", "/api/shop/products", token=token, body={
                "artworkId": artwork_ids[artwork_index], "name": name, "description": description,
                "price": price, "stockQuantity": stock})
            print("  article :", name)
    print("Claude Monet : contenu pret.")


if __name__ == "__main__":
    main()
