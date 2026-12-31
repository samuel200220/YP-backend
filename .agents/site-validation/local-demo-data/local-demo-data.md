# Données de démonstration locales

## 2026-12-23 — Préparation des comptes et contenus

### Agent
Copilot

### Sujet
Données locales de la galerie, boutique, événements et atelier.

### Tâches réalisées
- Création des huit comptes de peintres via le script local documenté
  `scripts/seed-pending-painters.mjs`.
- Chargement des contenus via `scripts/seed-contenu.py`.
- Approbation locale du Business Actor et de l'organisation de Léonard de Vinci.
- Mise à jour de `atelier.md` pour documenter l'ordre requis et l'approbation
  si l'auto-provisionnement est désactivé.

### Décisions et résultats
- La première tentative a échoué car le profil auteur Léonard de Vinci
  référencé par le contenu pédagogique n'existait pas encore. Le chargement a
  réussi après la création des profils requis.
- Le seeder a ensuite ajouté les œuvres, produits, événements, actualités et
  contenus d'atelier sans erreur.
- Les comptes de démonstration sont réservés à l'environnement local.

### Validations effectuées
- Les deux scripts locaux se sont terminés avec le code de sortie 0.
- Les pages galerie, boutique et événements ont répondu HTTP 200 et affichent
  des images de contenu.

### Points restant à traiter
- Aucun pour le seed local.

### Fichiers concernés
- `../../../atelier.md`
- `../../../scripts/seed-pending-painters.mjs`
- `../../../scripts/seed-contenu.py`
- `../site-validation.md`
