# Notation & avis de l'application — Guide de test

Cette fonctionnalité permet à un utilisateur connecté (acheteur **ou** artiste) de
**noter l'application YowPainter** (score en étoiles + retour) et de **laisser un
avis/témoignage** sur l'application. Les témoignages sont affichés publiquement sur
la page d'accueil.

> **Ce n'est pas** une notation par œuvre. Le kernel réserve ce module à la notation
> de l'**application** (`entityType = APPLICATION`). Voir la fin du document pour le
> pourquoi.

---

## 1. Architecture

Flux classique **frontend → backend → kernel** :

```
Utilisateur (UI)
   │  POST /api/ratings/rate | /testimonials  (JWT)
   ▼
Backend YowPainter  (AppRatingService)
   │  /api/v1/ratings/*  (X-Client-Id/X-Api-Key + bearer)
   ▼
Kernel Core — module « ratings » (vertical-apps)
```

- Tout est keyé sur un **identifiant d'application fixe** avec `entityType = APPLICATION`.
- Config backend : `app.rating.application-id` (défaut `7e5c9a10-0000-4000-8000-000000000001`, surchargeable par `APP_RATING_APPLICATION_ID`).
- Le backend traduit le JWT de l'utilisateur en `kernelUserId` (l'auteur côté kernel).

### Endpoints backend

| Méthode | Chemin | Accès | Rôle |
|---|---|---|---|
| POST | `/api/ratings/rate` | connecté | Noter (score 1..5 + `feedback?`) |
| POST | `/api/ratings/like` | connecté | J'aime / je n'aime pas (`{isLike}`) |
| POST | `/api/ratings/testimonials` | connecté | Laisser un avis (`{content}`) |
| GET | `/api/ratings/me` | connecté | Ma position (liké / disliké) |
| GET | `/api/public/ratings/testimonials` | **public** | Liste des avis |
| GET | `/api/public/ratings/stats` | **public** | Totaux likes / dislikes |

---

## 2. Tester par l'interface (le plus simple)

### Pré-requis
- Le frontend et le backend tournent, **connectés à la même base** (cf. le piège des deux BD dans `billing_front.md §1.1`).
- Un compte **utilisateur connecté** (acheteur ou artiste). Le compte doit être lié au kernel (`kernelUserId` non nul) — c'est le cas après une connexion normale.

### Parcours
1. Aller sur la **page d'accueil** (`/fr`, `/en` ou `/de`).
2. Descendre jusqu'à la section **« They trust YowPainter »** (Témoignages).
3. Cliquer sur **« Donner mon avis »** (bouton sous le sous-titre).
   - Si **non connecté** → redirection vers `/login`.
   - Si **connecté** → une modale s'ouvre.
4. Dans la modale :
   - Choisir une **note** (1 à 5 étoiles) — obligatoire.
   - Écrire un **avis** (optionnel) — s'il est rempli, il est publié comme témoignage public.
   - Cliquer **Envoyer**.
5. Un toast **« Merci ! »** confirme l'enregistrement.
6. La liste des témoignages se **rafraîchit** : ton avis apparaît dans la grille (s'il était non vide).

> Tant qu'aucun avis réel n'existe, la section affiche des **témoignages de démonstration** (contenu i18n). Dès qu'un avis réel est publié, ce sont les **avis réels du kernel** qui s'affichent.

---

## 3. Tester par API (curl)

### 3.1 Récupérer un JWT (connexion)
```bash
TOKEN=$(curl -s -X POST http://localhost:8090/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"acheteur@example.com","password":"<mot de passe>"}' \
  | jq -r '.accessToken')
```

### 3.2 Noter l'application
```bash
curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST http://localhost:8090/api/ratings/rate \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"score":5,"feedback":"Plateforme élégante et fluide"}'
```

### 3.3 Laisser un avis / témoignage
```bash
curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST http://localhost:8090/api/ratings/testimonials \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"content":"J avais jamais trouve autant d artistes de qualite."}'
```

### 3.4 J'aime l'application (optionnel)
```bash
curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST http://localhost:8090/api/ratings/like \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"isLike":true}'
```

### 3.5 Lire les résultats (public, sans token)
```bash
# Liste des avis (du plus récent au plus ancien)
curl -s http://localhost:8090/api/public/ratings/testimonials | jq

# Totaux likes / dislikes
curl -s http://localhost:8090/api/public/ratings/stats | jq

# Ma position (avec token)
curl -s http://localhost:8090/api/ratings/me -H "Authorization: Bearer $TOKEN" | jq
```

**Attendu :** après §3.2/§3.3, `GET /api/public/ratings/testimonials` renvoie ton avis
(`{id, authorName, content, createdAt}`), et `/stats` reflète les likes.

---

## 4. Vérifications

| Où | Quoi vérifier |
|---|---|
| **UI — section Témoignages** | Ton avis apparaît après envoi (rafraîchissement auto) |
| **API — `/api/public/ratings/testimonials`** | L'avis est présent avec `authorName` et `content` |
| **API — `/api/public/ratings/stats`** | `totalLikes` augmente après un like |
| **Logs backend** | Un appel `POST .../api/v1/ratings/rate-application` et `/comments` part vers le kernel |
| **Kernel (direct)** | `GET /api/v1/ratings/comments/by-entityId?entityId=<app-id>` liste les avis |

---

## 5. Dépannage

| Symptôme | Cause probable |
|---|---|
| `Compte non lié au kernel : impossible de noter` | L'`AppUser` n'a pas de `kernelUserId` — se reconnecter (le login le renseigne) |
| Redirigé vers `/login` en cliquant « Donner mon avis » | Non connecté — comportement attendu |
| L'avis n'apparaît pas | Frontend et backend sur **deux bases/kernels différents**, ou le contenu était vide (une note sans texte ne crée pas de témoignage) |
| 401 sur `/api/ratings/*` | Token absent/expiré |
| 500 côté kernel sur l'écriture | Vérifier que `entityType = APPLICATION` (les autres types sont rejetés par une contrainte kernel) et que `app.rating.application-id` est un UUID valide |
| La section montre toujours les témoignages de démo | Aucun avis réel encore publié, ou l'appel `GET /api/public/ratings/testimonials` échoue (backend injoignable) |

---

## 6. Pourquoi « application » et non « par œuvre » ?

Le module `ratings` du kernel a été conçu pour noter **l'application** :

- Les écritures n'acceptent que `entity_type = APPLICATION` (une **contrainte CHECK**
  en base rejette `ARTWORK`, `PRODUCT`, etc. — vérifié en direct).
- Les endpoints dédiés `/api/yowpainter/artworks/{id}/likes|comments` existent mais
  exigent que l'**œuvre existe dans la base du kernel**, or les œuvres YowPainter sont
  stockées **localement** et non synchronisées.

Les likes/commentaires **par œuvre** restent donc gérés **localement** par le backend
(inchangés, fonctionnels). Ce module-ci ne concerne que la notation de la plateforme.

---

## Références
- `AppRatingService` / `AppRatingController` — backend (`modules/feedback`)
- `KernelRatingHttpAdapter` — appels vers `/api/v1/ratings`
- `src/lib/services/AppRatingService.ts`, `components/feedback/RateAppModal.tsx`,
  `components/layout/Testimonials.tsx` — frontend
- Config : `app.rating.application-id` (`application.yml`)
