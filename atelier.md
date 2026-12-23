# Espace atelier — environnement de test local

Ce guide permet de faire tourner l'espace atelier (fiches, roadmaps, catégories,
techniques, tableau de bord artiste) de bout en bout en local, sans Kernel réel :
PostgreSQL dans Docker, le **kernel-stub** à la place du Kernel, le backend et le
frontend en local.

> Tous les identifiants ci-dessous sont des valeurs de démonstration, valables
> uniquement avec le kernel-stub et une base locale. Ne jamais les utiliser
> ailleurs, ni exécuter le seed SQL sur une base de production.

## Identifiants de test

| Rôle | E-mail | Mot de passe | Connexion |
|---|---|---|---|
| Peintre | `claire-lescure@yowpainter.test` | `PainterLocal123!` | `/fr/login` |
| Administrateur | `admin@yowpainter.test` | `AdminLocal123!` | `/fr/admin/login` |
| Compte système (technique) | `system@yowpainter.test` | `SystemLocal123!` | Utilisé par le backend, pas pour se connecter |

Ces valeurs viennent de `.env.local` (copié depuis `.env.example`) :
`KERNEL_STUB_TEST_EMAIL` / `KERNEL_STUB_TEST_PASSWORD`,
`KSM_KERNEL_BOOTSTRAP_ADMIN_USERNAME` / `KSM_KERNEL_BOOTSTRAP_ADMIN_PASSWORD`,
`KSM_KERNEL_SYSTEM_USER_EMAIL` / `KSM_KERNEL_SYSTEM_USER_PASSWORD`. Si vous les
changez, relancez le stub.

### Les autres peintres du seed

Le seed SQL crée 14 peintres (profils, fiches, roadmaps) pour remplir l'atelier.
**Seule Claire Lescure possède un compte dans le kernel-stub** : les 13 autres
s'affichent dans l'atelier mais ne peuvent pas se connecter, et leur e-mail ne
peut pas être réinscrit (« Un utilisateur avec cet email existe deja »).

Profils d'affichage : Aurélie Bonnet, Élise Pontier, Guillaume Ferrand,
Hugo Desjardins, Jean-Marc Olivier, Lucie Saunier, Marc Renaud,
Marie-Hélène Vu, Nathalie Perrin, Pierre Lavigne, Raphaël Bouvier,
Sophie Dumas, Thomas Collet (e-mails `prenom-nom@yowpainter.test`).

Pour tester avec un autre peintre, inscrivez-en un depuis `/fr/register` (le champ
« type de peinture » est obligatoire). Son compte reste **en attente** : il ne peut
rien publier tant que l'administrateur ne l'a pas approuvé dans « Modération des
peintres » (`KSM_KERNEL_AUTO_PROVISION_ARTISTS=false`).

`node scripts/seed-pending-painters.mjs` (kernel-stub et backend démarrés) inscrit
8 peintres célèbres en attente de validation, mot de passe `PainterLocal123!`.
Comptes de démonstration locaux uniquement.

Pour remplir la plateforme (fiches, roadmaps, boutique, œuvres, soirées,
actualités et un compte collectionneur), la plateforme et le seed SQL doivent
être prêts. Le contenu pédagogique référence notamment Léonard de Vinci :
si son profil local n'existe pas encore, lancez d'abord
`node scripts/seed-pending-painters.mjs` (kernel-stub et backend démarrés).
Si l'auto-provisionnement des artistes est désactivé, approuvez les peintres
nécessaires dans l'administration avant de charger leurs œuvres.

Lancez ensuite `python3 scripts/seed-contenu.py` (Pillow requis). Collectionneur :
`collectionneur@yowpainter.test` / `CollecLocal123!`.

## Prérequis

- Java 17+ et Maven 3.9+
- Docker avec Docker Compose
- Node.js (18+) et npm

## 1. Configuration

Depuis `YP-backend/` :

```bash
cp .env.example .env.local
```

Les valeurs par défaut fonctionnent telles quelles avec le conteneur PostgreSQL
du `docker-compose.yml` (`postgres` / `landry`, base `yowpainter_bd`). Si votre
conteneur utilise un autre mot de passe, mettez-le dans `PGPASSWORD`.

## 2. Lancer PostgreSQL

Seul le conteneur `db` est nécessaire :

```bash
docker compose up -d db
```

## 3. Lancer le kernel-stub

Dans un terminal séparé :

```bash
cd kernel-stub
node server.js
```

Le stub écoute sur `http://localhost:8080` et lit automatiquement
`../.env.local` (et `../.env.stub.local` s'il existe, pour surcharger ses
paramètres). Au démarrage, il crée lui-même les comptes du tableau ci-dessus :

```
[kernel-stub] seeded test painter: claire-lescure@yowpainter.test
[kernel-stub] listening on 127.0.0.1:8080
```

## 4. Seed du kernel-stub

Le seed du stub est appliqué automatiquement à chaque démarrage. Pour le
réappliquer sans redémarrer (par exemple après avoir supprimé des comptes),
depuis `YP-backend/` et avec le stub lancé :

```bash
bash scripts/seed-kernel-stub.sh
```

Le script appelle `POST /__admin/seed` avec le jeton `KERNEL_STUB_ADMIN_TOKEN`.
Il est idempotent : il recrée les comptes manquants sans dupliquer les autres.

L'état du stub (comptes inscrits, organisations, produits) est conservé entre
deux redémarrages dans `kernel-stub/data/state.json` (ignoré par git). Pour
repartir de zéro, arrêtez le stub, supprimez ce fichier, puis relancez-le.

## 5. Lancer le backend

Dans un autre terminal, depuis `YP-backend/` :

```bash
mvn clean spring-boot:run -Dspring-boot.run.profiles=local
```

Au premier lancement, Liquibase crée le schéma (migrations
`src/main/resources/db/changelog/public/V1` à `V5`). Le `clean` évite que Maven
réutilise un ancien changelog resté dans `target/`.

- API : `http://localhost:8090`
- Swagger : `http://localhost:8090/swagger-ui.html`

## 6. Seed de la base de données

**Le backend doit avoir démarré au moins une fois** (les tables doivent exister).
Puis, depuis `YP-backend/` :

```bash
bash scripts/seed-test-data.sh
```

Le script exécute `scripts/seed-test-data.sql` dans le conteneur `db`, sur la
base `POSTGRES_DB` du conteneur (`yowpainter_bd`). Il insère :

- 14 peintres et l'administrateur (profils) ;
- 11 catégories, des techniques et des tags ;
- 29 fiches et 5 roadmaps (3 publiées, 1 en relecture, 1 en brouillon : seules
  les publiées apparaissent dans l'atelier public) ;
- des questions de la communauté.

Il est idempotent (`ON CONFLICT`) : il peut être relancé sans erreur.

## 7. Lancer le frontend

Depuis `YP-Frontend/` :

```bash
npm install
npm run dev
```

En développement, le frontend appelle `http://localhost:8090` (modifiable avec
`NEXT_PUBLIC_API_URL`). Ouvrez `http://localhost:3000/fr/atelier`.

## Vérification rapide

```bash
# API publique de l'atelier
curl -s http://localhost:8090/api/public/knowledge/categories | head -c 200

# Connexion de la peintre de test
curl -s -H 'Content-Type: application/json' \
  -d '{"email":"claire-lescure@yowpainter.test","password":"PainterLocal123!"}' \
  http://localhost:8090/api/auth/login | head -c 200
```

Parcours à tester dans le navigateur :

1. `/fr/atelier` : fiches, roadmaps, catégories et techniques s'affichent.
2. `/fr/atelier/fiches/impasto` : détail d'une fiche.
3. Connexion en tant que Claire, puis tableau de bord artiste
   (`/fr/artdashboard`) : créer, modifier et supprimer une fiche.
4. Connexion admin sur `/fr/admin/login` : modération et journal d'audit.

## Problèmes fréquents

| Symptôme | Cause | Solution |
|---|---|---|
| `SCRAM-based authentication, but no password was provided` | `.env.local` absent, ou `PGPASSWORD` vide | Créer `.env.local` (étape 1) |
| `column ... does not exist` au démarrage | Ancien changelog dans `target/` | `mvn clean spring-boot:run ...` |
| `relation ... does not exist` pendant le seed SQL | Backend jamais démarré | Lancer le backend une fois (étape 5) |
| `Email or password is invalid` pour un peintre du seed | Seule Claire a un compte stub | Utiliser Claire ou inscrire un nouveau peintre |
| `Connection refused` vers le port 8080 | kernel-stub non lancé | Étape 3 |
