# Atelier YowPainter — Workflow complet de test

Ce guide décrit le **workflow complet pour tester toutes les fonctionnalités de l'espace Atelier et de ses débouchés** (pages publiques, recherche, toile de dessin, devoirs/corrections, questions visiteurs, tableau de bord artiste pour fiches & roadmaps, et modération administrateur), en local comme en environnement déployé.

---

## 1. Environnements & prérequis

### Variables de référence
- **Environnement déployé (dev/prod) :**
  - Frontend : `https://painter-dev.yowyob.com`
  - Backend : `https://painter-dev.yowyob.com/painter-api`
- **Environnement local :**
  - Frontend : `http://localhost:3000`
  - Backend : `http://localhost:8090` (Swagger : `http://localhost:8090/swagger-ui.html`)

### Démarrage rapide en local (PostgreSQL + `kernel-stub` + seed)

> Uniquement pour un environnement local de démonstration. Ne jamais exécuter le seed SQL sur la base de production.

```bash
# 1. Configurer .env.local (si absent)
cp .env.example .env.local

# 2. Démarrer PostgreSQL
docker compose up -d db

# 3. Démarrer le kernel-stub (terminal séparé)
cd kernel-stub && node server.js

# 4. Démarrer le backend (terminal séparé)
mvn clean spring-boot:run -Dspring-boot.run.profiles=local

# 5. Peupler les données de test Atelier (idempotent, après le 1er démarrage du backend)
bash scripts/seed-test-data.sh

# 6. Démarrer le frontend (terminal séparé)
cd yowpainter-frontend && npm install && npm run dev
```

**Comptes de démonstration locaux (`kernel-stub`) :**
| Rôle | E-mail | Mot de passe | Page de connexion |
|---|---|---|---|
| Peintre validé | `claire-lescure@yowpainter.test` | `PainterLocal123!` | `/fr/login` |
| Administrateur | `admin@yowpainter.test` | `AdminLocal123!` | `/fr/admin/login` |

*(En environnement connecté au vrai Kernel, utiliser un compte `ARTIST` validé (`ACTIVE`), un compte `ARTIST` en attente (`PENDING`) pour tester la garde, et un compte `ADMIN`.)*

---

## 2. Vérifications automatisées (avant les tests manuels)

```bash
# Tests unitaires et HTTP du module Atelier (backend)
mvn test -o -Dtest="Knowledge*Test,AtelierTutorTest,BasicExerciseTutorTest,ExerciseSupportTest,SheetRoadmapsEnricherTest"

# Suite complète backend
mvn test -o

# Vérification TypeScript frontend
cd yowpainter-frontend && npx tsc --noEmit
```

**Attendu :** `BUILD SUCCESS` (0 échec backend) et 0 erreur TypeScript frontend.

---

## 3. Workflow de test fonctionnel (pas à pas)

Définir une variable `API` pour les vérifications `curl` :
```bash
# En local :
API="http://localhost:8090"
# Ou en ligne :
# API="https://painter-dev.yowyob.com/painter-api"
```

---

### Étape 1 — Points d'entrée vers l'Atelier
1. Ouvrir la page d'accueil (`/fr`).
2. Cliquer sur le **bouton flottant Studio** en haut à droite (`AtelierFab`).
   - **Attendu :** navigation vers `/fr/atelier`, puis disparition automatique du bouton flottant une fois dans `/atelier`.
3. Revenir sur `/fr`, descendre jusqu'à la section **Atelier** (`LandingAtelier`) et cliquer sur le CTA.
   - **Attendu :** navigation vers `/fr/atelier`.

---

### Étape 2 — Page d'accueil Atelier (`/fr/atelier`)
1. Vérifier le bloc **Quelques chiffres** : nombre de fiches publiées, de roadmaps publiées et de disciplines racines (doivent correspondre au backend, aucune donnée fictive).
2. Vérifier la section **Toutes les disciplines** (`Peinture`, `Dessin`, `Sculpture`, `Gravure`, `Mixed Media`) :
   - **Attendu :** le compteur de `Peinture` agrège les fiches de toutes ses sous-catégories (`Technique`, `Pigment`, `Médium`, `Support`, `Sécurité`, `Outil`).
3. Vérifier la **Roadmap à la Une** (3 premières étapes affichées + aperçu d'une fiche) et les **3 fiches techniques récentes**.
4. Vérifier la section **Questions des visiteurs** (liste des questions récentes + formulaire).

**Contrôle API :**
```bash
curl -s "$API/api/public/knowledge/categories"
curl -s "$API/api/public/knowledge/sheets?size=5"
curl -s "$API/api/public/knowledge/roadmaps?size=5"
```

---

### Étape 3 — Recherche interne & complément en ligne (Wikipédia)
1. **Recherche trouvée en interne :** dans la barre de recherche de `/fr/atelier`, taper `glacis` ou `impasto`.
   - **Attendu :** après ~300 ms, une liste déroulante affiche les fiches et/ou roadmaps correspondantes ; navigation au clavier (`↑`, `↓`, `Entrée`, `Échap`) fonctionnelle.
2. **Recherche absente de la plateforme (visiteur non connecté) :** taper un terme absent (ex. `pointillisme`).
   - **Attendu :** message *« Aucune fiche ni roadmap sur YowPainter »* + lien invitant à se connecter pour chercher en ligne.
3. **Recherche absente de la plateforme (utilisateur connecté) :** se connecter puis retaper `pointillisme`.
   - **Attendu :** appel `GET /api/knowledge/online-search?q=pointillisme&lang=fr` → affichage de résultats Wikipédia avec titre, extrait et lien externe ouvrant un nouvel onglet.

---

### Étape 4 — Catégories (`/fr/atelier/categories`) & Filtrage des fiches (`/fr/atelier/fiches`)
1. Ouvrir `/fr/atelier/categories`.
   - **Attendu :** affiche toutes les disciplines racines + les sous-catégories contenant au moins une fiche publiée, avec compteurs agrégés pour les racines.
   - Tester la barre de recherche (par nom de catégorie ou titre/tag de fiche).
2. Cliquer sur la carte **Peinture** (ou depuis `/fr/atelier`).
   - **Attendu :** ouvre `/fr/atelier/fiches?categorie=peinture` et **pré-coche automatiquement** les sous-catégories de Peinture ayant des fiches (ex. `Technique`, `Pigment`, `Médium`, `Support`…).
3. Sur `/fr/atelier/fiches`, tester :
   - La recherche par mot-clé (ex. `huile`, `vernis`).
   - Le cochage/décochage de plusieurs catégories.
   - Les tris : `Alphabétique`, `Niveau`, `Durée`.
   - Le bouton **Réinitialiser les filtres**.
   - Un terme sans résultat → déclenche le bloc de recherche en ligne (`OnlineResults`).

---

### Étape 5 — Consultation d'une fiche technique (`/fr/atelier/fiches/{slug}`)
1. Cliquer sur une fiche (ex. `/fr/atelier/fiches/impasto`).
2. **Attendu :**
   - Fil d'Ariane (`Atelier / Fiches / <Titre>`), synthèse, sections complètes, nuancier (si `swatch` renseigné), code pigment (si renseigné), niveau, durée, médium, mots-clés.
   - Bouton **Imprimer cette fiche** (déclenche `window.print()`).
   - Bloc **Présente dans les parcours** (si référencée par une roadmap publiée) avec lien cliquable vers la roadmap.
   - Bloc **Fiches similaires** en bas de page.
3. Tester une URL inexistante (`/fr/atelier/fiches/slug-inexistant`).
   - **Attendu :** affichage propre *« Fiche introuvable »* avec bouton retour (HTTP `404` côté API).
4. **Compteur de vues :**
   ```bash
   # Incrémente viewCount
   curl -s "$API/api/public/knowledge/sheets/impasto" | grep -o '"viewCount":[0-9]*'
   # N'incrémente pas viewCount
   curl -s "$API/api/public/knowledge/sheets/impasto?countView=false" | grep -o '"viewCount":[0-9]*'
   ```

---

### Étape 6 — Techniques picturales (`/fr/atelier/techniques`)
1. Ouvrir `/fr/atelier/techniques`.
2. Filtrer par texte (ex. `glacis`) puis par niveau (`Débutant`, `Intermédiaire`, `Avancé`, `Tous les niveaux`).
3. **Attendu :**
   - Les techniques associées à une fiche publiée affichent **« Voir la fiche → »** (lien valide).
   - Les techniques sans fiche publiée affichent *« Fiche à venir »*.
   - Un filtre vide affiche un état vide avec bouton **Réinitialiser la recherche**.

---

### Étape 7 — Roadmaps / Parcours (`/fr/atelier/roadmaps` & `/fr/atelier/roadmaps/{slug}`)
1. Ouvrir `/fr/atelier/roadmaps` : vérifier la liste des parcours publiés et la barre de recherche.
2. Cliquer sur une roadmap → `/fr/atelier/roadmaps/{slug}`.
3. **Attendu :**
   - En-tête (audience, résumé, lien source si présent, durée, niveau, nombre de fiches liées).
   - Plan du parcours à gauche + carrousel d'étapes à droite avec barre de progression.
   - Boutons **Précédent / Suivant** et clic direct sur une étape du plan.
   - Fiches liées à l'étape cliquables vers `/fr/atelier/fiches/{slug}`.
   - En bas de page, section **Exercice final** avec bouton **🎨 Faire l'exercice dans l'atelier** qui ouvre la toile de dessin.

---

### Étape 8 — Exposition d'œuvres (`/fr/atelier/oeuvres`)
1. Ouvrir `/fr/atelier/oeuvres`.
2. **Attendu :**
   - Les œuvres affichées proviennent du backend (`GET /api/public/artworks/latest`), **aucune œuvre fictive/mockée**.
   - Si aucune œuvre n'est publiée en base, affichage d'un état vide propre avec lien vers `/fr/atelier/fiches`.
   - Clic sur une œuvre ou sur *« Ouvrir la galerie complète »* → redirige vers `/fr/galerie`.

---

### Étape 9 — Toile de dessin, Mélangeur & Devoirs / Correction (`PaintCanvas` + `ExercisePanel`)
1. **Toile libre :** sur `/fr/atelier`, cliquer sur **Ouvrir la toile à dessin** (ou sur le bouton flottant 🎨 en bas à droite).
   - Tester les outils : crayon, pinceau, calligraphie, aérographe, surligneur, gomme, remplissage, formes, pipette.
   - Tester **Annuler (Ctrl+Z)**, **Rétablir (Ctrl+Y)**, **Importer une image de fond**, **Télécharger l'œuvre** (export PNG), **Tout effacer**, et fermeture via `Échap` ou `✕`.
   - Basculer sur l'onglet **🎨 Mélanger les couleurs** : doser des pigments en parts (modèle Kubelka-Munk) et utiliser la couleur obtenue sur la toile.
   - Vérifier qu'aucun bouton de « dessin IA aléatoire » mocké n'existe plus.
2. **Devoir d'une fiche :**
   - Ouvrir une fiche publiée (ex. `/fr/atelier/fiches/sfumato` ou `/fr/atelier/fiches/impasto`), puis ouvrir la toile 🎨.
   - **Attendu :** le panneau **📝 Votre devoir** s'affiche au-dessus de la toile (`GET /api/public/knowledge/sheets/{slug}/exercise`) avec titre, étapes et palette de couleurs cliquables.
   - Dessiner sur la toile (ou réaliser le mélange demandé si type `Mélange`), puis cliquer sur **✅ Terminer**.
   - **Attendu :** appel `POST /api/public/knowledge/sheets/{slug}/exercise/review` → retour d'une note `/100`, appréciation, compréhension, points forts (`✔`) et axes d'amélioration (`➜`).
   - *(Note : sans `GEMINI_API_KEY` ni `ANTHROPIC_API_KEY`, le backend utilise le correcteur automatique `BasicExerciseTutor` et indique « Contrôle automatique ». Avec clé configurée, le tuteur IA est utilisé avec limite de 10 corrections/heure par IP et repli automatique en cas d'erreur.)*
3. **Exercice final d'une roadmap :**
   - Ouvrir une roadmap publiée (`/fr/atelier/roadmaps/{slug}`), cliquer sur **🎨 Faire l'exercice dans l'atelier**.
   - **Attendu :** le panneau **📝 Exercice final** charge `GET /api/public/knowledge/roadmaps/{slug}/exercise` et **✅ Terminer** soumet vers `POST /api/public/knowledge/roadmaps/{slug}/exercise/review`.

---

### Étape 10 — Questions des visiteurs
1. **Depuis `/fr/atelier` :** remplir le formulaire *« Poser une question »* (texte obligatoire, nom optionnel) et soumettre.
2. **Depuis le widget flottant ❓ (`FloatingQuestionWidget`) :** sur n'importe quelle sous-page de `/fr/atelier/*`, ouvrir le bouton ❓ (tester aussi le déplacement par la barre de titre et le redimensionnement), poser une deuxième question et envoyer.
3. **Attendu :**
   - Appel `POST /api/public/knowledge/questions` → HTTP `201 Created`.
   - Message de confirmation et apparition immédiate dans *« Interrogations récentes »* sur `/fr/atelier` avec le badge **○ En attente d'un peintre**.

---

### Étape 11 — Débouché Espace Artiste (`/fr/artdashboard`)

Se connecter avec un compte **artiste validé (`ACTIVE`)**, puis ouvrir `/fr/artdashboard` → onglet **Fiches** (ou accéder directement via `/fr/artdashboard?tab=fiches`).

#### 11.1 Garde artiste non validé (`PendingArtistGuard`)
- Avec un compte artiste en statut `PENDING` : toute tentative `POST`/`PUT`/`DELETE` sur `/api/knowledge/**` doit être refusée en **HTTP `403`** (*« Votre compte peintre doit d'abord etre verifie par un administrateur »*).

#### 11.2 Gestion des Fiches (`FicheManager`)
1. Cliquer sur **Nouvelle fiche**.
2. Vérifier la validation formulaire : tant que tous les champs obligatoires (y compris le **Devoir de la fiche** : titre, 1 à 4 étapes, au moins 1 couleur ou 2 pour un mélange) ne sont pas remplis, les boutons **Brouillon** et **Publier** restent désactivés avec la liste des champs manquants.
3. Remplir tous les champs et cliquer sur **Brouillon** (`POST /api/knowledge/sheets`).
   - **Attendu :** la fiche apparaît dans *Mes fiches* avec statut **Brouillon** et **n'apparaît pas** dans `/fr/atelier/fiches`.
4. Cliquer sur **Modifier**, ajuster un texte, puis cliquer sur **Publier** (`PUT` + `POST /api/knowledge/sheets/{id}/submit`).
   - **Attendu :** statut **Publié** → la fiche et son devoir sont immédiatement visibles sur `/fr/atelier/fiches` et `/fr/atelier/fiches/{slug}`.
5. Cliquer sur **Modifier** sur la fiche publiée : vérifier l'avertissement indiquant qu'une modification repasse la fiche en brouillon.
6. Tester **Archiver** (`POST .../archive` → disparaît du catalogue public), **Republier** (`POST .../restore` → réapparaît), puis **Supprimer** (`DELETE /api/knowledge/sheets/{id}` avec modale de confirmation).

#### 11.3 Gestion des Roadmaps (`RoadmapManager`)
1. Depuis `/fr/atelier/roadmaps`, cliquer sur **Créer une roadmap** ou **Proposer un parcours**.
   - **Attendu :** redirige vers `/fr/artdashboard?tab=fiches&section=roadmaps` et ouvre directement la sous-section **Roadmaps (parcours)** *(accessible aussi par le bouton pilule **Roadmaps (parcours)** dans l'onglet Fiches)*.
2. Cliquer sur **Nouvelle roadmap**.
3. Renseigner titre, public visé, durée, niveau, catégorie (optionnelle) et présentation.
4. Ajouter 2 étapes, tester les boutons **Monter (▲)**, **Descendre (▼)** et **Supprimer une étape**.
5. Associer au moins une fiche publiée à une étape via le sélecteur `+ Associer une fiche à cette étape…` (et tester le retrait via `×`).
6. Tester l'enregistrement en **Brouillon** (`POST /api/knowledge/roadmaps`) puis la **Publication** (`POST /api/knowledge/roadmaps/{id}/submit`).
   - **Cas d'erreur à vérifier :** si une étape référence une fiche encore en `DRAFT`, la publication doit être refusée avec un message explicite (*« Ces fiches doivent etre publiees avant de soumettre la roadmap »*) tout en conservant le brouillon.
   - **Cas nominal :** avec des fiches publiées, la roadmap passe en **Publié** et apparaît sur `/fr/atelier/roadmaps` et `/fr/atelier/roadmaps/{slug}` (avec son exercice final personnalisé ou composé automatiquement).
7. Tester **Archiver**, **Republier** et **Supprimer**.

#### 11.4 Réponses aux questions des visiteurs (`VisitorQuestions`)
1. En bas de la sous-section **Fiches techniques**, vérifier que les questions posées à l'étape 10 apparaissent dans la liste des questions en attente.
2. **Test réponse texte :** rédiger une réponse dans le champ texte sur la 1ʳᵉ question et envoyer (`POST /api/knowledge/questions/{id}/link` avec `{ "answerText": "..." }`).
3. **Test réponse par fiche :** sélectionner une fiche publiée pour la 2ᵉ question et cliquer sur répondre (`{ "sheetId": "..." }`), ou tester le bouton **Créer une fiche** (ouvre la modale de création pré-remplie avec la question).
4. Revenir sur `/fr/atelier` :
   - **Attendu :** les deux questions affichent le badge **● Répondu**, avec le texte de la réponse pour la 1ʳᵉ et le lien **Voir la réponse →** vers la fiche pour la 2ᵉ.

---

### Étape 12 — Débouché Espace Admin (`/fr/admin/moderation`)

Se connecter sur `/fr/admin/login` avec un compte `ADMIN`, puis ouvrir `/fr/admin/moderation`.

1. Basculer sur l'onglet **Fiches et roadmaps** (`ContentModeration`).
2. **Attendu :** affiche la file d'attente des contenus en statut `REVIEW` (`GET /api/admin/knowledge/moderation/queue` — ex. avec le seed local, la fiche *Le glacis* et 1 roadmap sont en `REVIEW`).
3. Déplier un élément pour charger son détail complet (`GET /api/admin/knowledge/moderation/{sheets|roadmaps}/{id}` : sections, tags, étapes et statut de chaque fiche).
4. **Test Rejet :** rejeter un contenu avec un motif saisi (`POST .../reject`).
   - **Attendu :** disparaît de la file ; côté artiste, le statut passe à **Rejeté** et le motif s'affiche à l'ouverture en édition.
5. **Test Approbation :** approuver un contenu (`POST .../approve`).
   - **Attendu :** passe en **Publié**, l'auteur est notifié et le contenu devient visible dans `/fr/atelier`.

#### Endpoints backend complémentaires (API / Swagger)
Ces endpoints du module `knowledge` peuvent être validés directement via Swagger (`/swagger-ui.html`) ou `curl` :

```bash
# 1. Statistiques Atelier de l'artiste connecté (JWT ARTIST)
curl -s -H "Authorization: Bearer $ARTIST_TOKEN" "$API/api/knowledge/stats/me"

# 2. Carte des peintres & spécialités (public)
curl -s "$API/api/public/knowledge/painters"
curl -s "$API/api/public/knowledge/specialties"

# 3. Signalement d'un contenu (public) puis traitement (JWT ADMIN)
curl -s -X POST -H "Content-Type: application/json" \
  -d '{"targetType":"SHEET","targetId":"<SHEET_UUID>","reason":"Contenu inexact"}' \
  "$API/api/public/knowledge/reports"
curl -s -H "Authorization: Bearer $ADMIN_TOKEN" "$API/api/admin/knowledge/reports?status=OPEN"

# 4. Administration taxonomie (JWT ADMIN) : catégories, tags, techniques
curl -s -X POST -H "Authorization: Bearer $ADMIN_TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Pastel sec","level":"BEGINNER","description":"Technique au pigment pur"}' \
  "$API/api/admin/knowledge/techniques"

# 5. Suppression d'une question abusive (JWT ADMIN)
curl -s -X DELETE -H "Authorization: Bearer $ADMIN_TOKEN" "$API/api/admin/knowledge/questions/<QUESTION_UUID>"
```

---

## 4. Checklist de validation finale

- [ ] `mvn test -o` : tous les tests passent (0 échec).
- [ ] `npx tsc --noEmit` (frontend) : 0 erreur.
- [ ] `/fr/atelier` affiche des données 100 % backend (compteurs, disciplines avec agrégation des sous-catégories, roadmaps, fiches, questions).
- [ ] Clic sur une discipline racine (`Peinture`) filtre correctement `/fr/atelier/fiches?categorie=peinture`.
- [ ] Recherche interne + recherche en ligne Wikipédia (connecté) fonctionnelles.
- [ ] `/fr/atelier/oeuvres` charge les vraies œuvres publiques du backend (0 donnée mockée).
- [ ] Toile de dessin + mélangeur + devoirs fiche/roadmap + correction backend fonctionnels.
- [ ] Questions visiteurs (formulaire + widget flottant) créées en base et répondables par un artiste (texte ou fiche).
- [ ] Dashboard artiste : CRUD complet **Fiches** + **Roadmaps** opérationnel, garde `403` active pour un artiste `PENDING`.
- [ ] Dashboard admin (`/fr/admin/moderation`) : lecture détail, approbation et rejet avec motif opérationnels.

---

## 5. Dépannage rapide

| Symptôme | Cause probable | Solution |
|---|---|---|
| Liste de catégories vide dans `FicheManager` | Migrations Liquibase non jouées | Vérifier `spring.liquibase.enabled=true` (`V3__knowledge_module.sql` seed la taxonomie de base) |
| `403` à la création d'une fiche/roadmap | Compte artiste encore en statut `PENDING` | Valider l'artiste depuis l'espace Admin |
| Recherche en ligne (Wikipédia) ne s'affiche pas | Utilisateur non connecté ou requête < 2 caractères | Se connecter puis saisir un terme absent de la plateforme (≥ 2 caractères) |
| Correction d'exercice toujours en mode « Contrôle automatique » | `GEMINI_API_KEY` et `ANTHROPIC_API_KEY` non définis (ou quota 10/h atteint) | Comportement normal de repli ; renseigner une clé API pour activer le tuteur IA |
| `SCRAM-based authentication, but no password was provided` (local) | `.env.local` absent ou `PGPASSWORD` vide | Copier `.env.example` vers `.env.local` et renseigner le mot de passe PostgreSQL |
| `column ... does not exist` au démarrage local | Ancien changelog dans `target/` | Relancer avec `mvn clean spring-boot:run -Dspring-boot.run.profiles=local` |
