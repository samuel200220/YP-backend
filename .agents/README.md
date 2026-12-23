# YowPainter backend : journal des modifications et guide pour les agents

Documentation spécifique au dépôt backend `YP-backend`.
Base de départ : `8ed20dd`, branche `feat/migration-atelier`.
**Rien de ce qui suit n'est commité** à la date du 2026-12-14.

## Repères

| Sujet | Valeur |
|---|---|
| Backend | http://localhost:8090 (Spring Boot 4, Java) |
| Faux kernel | http://localhost:8080 (`kernel-stub/server.js`) |
| Base / Redis | conteneurs `yowpainter_postgres`, `yowpainter_redis` |
| Démarrer / arrêter | `bash scripts/demarrer.sh` / `bash scripts/arreter.sh` |
| Tests | `mvn test` |

Comptes de démonstration **locaux uniquement** :

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Admin | `admin@yowpainter.test` | `AdminLocal123!` |
| Peintre actif | `claire-lescure@yowpainter.test`, `leonard-de-vinci@yowpainter.test` | `PainterLocal123!` |
| Peintre en attente | `claude-monet@yowpainter.test` (tant qu'il n'est pas approuvé) | `PainterLocal123!` |
| Collectionneur | `collectionneur@yowpainter.test` | `CollecLocal123!` |

## 2026-12-13

### Validation des peintres par l'administrateur
- Nouveau peintre **en attente** : `KSM_KERNEL_AUTO_PROVISION_ARTISTS=false`.
- `config/PendingArtistGuard` : un peintre non validé ou refusé peut lire, pas écrire.
- Correctif : la connexion ou la lecture du profil activait un peintre en attente
  (`ArtistRegistrationStatus.guardActivation`, `AuthService`, `ArtistService`).
- Inscription : champ obligatoire « type de peinture » (`paintingInfo`, 30 caractères minimum), stocké dans `bio`.
- Admin : menu « Modération des peintres » (onglets « Peintres à vérifier » et « Fiches et roadmaps »),
  dossier avec ville, spécialités et type de peinture.
- Peintre : écran d'attente réactivé. Correctif : actualiser une page admin ou peintre renvoyait à la connexion
  (`useRequireRole`).
- `scripts/seed-pending-painters.mjs` : 8 peintres célèbres disparus en attente.

### Atelier et recherche
- Recherche en ligne (Wikipédia) pour les utilisateurs connectés quand la plateforme n'a rien :
  `GET /api/knowledge/online-search`, composant `OnlineResults`.
- Mélangeur de couleurs guidé (`ColorMixer`, onglets Dessiner / Mélanger).
- Écran peintre pour répondre aux questions des visiteurs (`VisitorQuestions`).
- `scripts/seed-test-data.sql` : contenu perdu restauré, correctif sur l'e-mail de Claire conservé.

## 2026-12-14

### Lancement de l'application
- Scripts `demarrer.sh`, `arreter.sh`, `backend.sh`. `arreter.sh` ne libère que les ports (base et Redis restent
  allumés pour un backend lancé à la main) ; `--tout` les arrête aussi.
- Règle : un agent qui lance la plateforme pour tester doit libérer les ports avant de rendre la main.
- `next.config.ts` : cache disque Turbopack désactivé en développement (sous-pages en 404),
  images du faux kernel autorisées en développement (boutique et soirées bloquées en chargement).
- Faux kernel : page `/mock-payment` (le paiement simulé répondait 404).

### Réponses aux visiteurs
- Réponse par texte en plus d'une fiche ou roadmap : colonne `answer_text` (migration `V6`),
  visible immédiatement sur `/fr/atelier`.

### Contenu de démonstration
- `scripts/seed-contenu.py` (+ `scripts/contenu/fiches.py`) : 50 fiches publiées, 13 roadmaps,
  œuvres, articles, soirées et actualités de Claire et Léonard, compte collectionneur.

### Devoirs de l'atelier (sur la page d'une fiche uniquement)
- Un devoir rédigé par fiche : `src/main/resources/atelier/devoirs.json` (clé = slug).
  Une nouvelle fiche sans devoir en reçoit un de l'IA, sinon un devoir générique.
- `GET /api/public/knowledge/sheets/{slug}/exercise`, `POST .../exercise/review`, composant `ExercisePanel`.
- Correction, dans l'ordre : Gemini (`GEMINI_API_KEY`), Claude (`ANTHROPIC_API_KEY` ou
  `ATELIER_AI_ENABLED=true`), sinon contrôle automatique (`BasicExerciseTutor`).
  10 corrections IA par heure et par adresse.
- Consignes concises : 2 ou 3 étapes (séparées par des retours à la ligne) et des pastilles de couleurs
  cliquables ; le contrôle automatique vérifie que les couleurs imposées sont utilisées.
- **Aucune correction n'a été essayée avec un vrai modèle** (pas de clé). L'appel Gemini est testé
  contre un faux serveur reproduisant la forme de réponse documentée.

### Roadmaps de peinture issues de programmes existants
- `scripts/contenu/roadmaps_reelles.py` (nouveau) : **29 roadmaps**, résumées en français d'après des
  programmes publiés (ateliers, écoles, musées, fabricants), chacune avec le lien de sa source.
  Sources consultées le 2026-12-14 ; adaptation libre, sans affiliation. Elles sont attribuées aux
  comptes de démonstration Claire et Léonard.
- `scripts/seed-contenu.py` : charge aussi ce fichier. Chargées dans la base locale : 42 roadmaps publiées (13 + 29).
- `scripts/contenu/fiches.py` et le nouveau fichier : la fiche `glacis` n'existe pas, liens remplacés par `velature`.
  La base locale est à jour.
- Frontend `lib/atelier/utils/roadmapUtils.ts` : `splitRoadmapSource` lit la dernière ligne du résumé
  (`Source : nom | https://...`, format à conserver).
- Frontend `atelier/roadmaps/[slug]/page.tsx` : lien « Adapté de ... » ; message d'une étape sans fiche reformulé.
- Vérifié : `tsc`, API (29 sources reconnues), pages en 200 après suppression de `.next`
  (les sous-pages répondaient de nouveau 404). Affichage du lien non contrôlé dans un navigateur.
- Sources de fiabilité inégale : trois viennent de Wikipédia, et certaines ne couvrent qu'une technique
  ou qu'une séance. Les durées marquées « À votre rythme » ne sont pas précisées par la source.

### Parcours du collectionneur
- « J'aime » enregistrés : `GET /api/me/likes`, `POST /api/me/likes/products/{id}` (table `product_like`,
  migration `V7`) ; œuvres via l'endpoint existant, qui accepte le slug ou l'identifiant du peintre.
  Frontend : `useFavorites`, `LikeButton`, onglet « Likes » réel (les données fictives sont retirées).
- Panier : bouton sur chaque article, galerie et page d'œuvre, limité au stock ; montant dans la barre ;
  vidé à la déconnexion.
- Commande : l'achat échouait depuis l'interface (identifiant envoyé à la place du slug). Stock vérifié et
  diminué, quantité minimale 1, paiement lancé à la commande (`PayOrderButton`), « Payer » dans « Mes achats ».
- Sécurité : on ne peut payer que sa propre commande, et seulement si elle est à payer.
- `X-Organization-Id` n'est plus envoyé par un acheteur ni vers les routes `/public/` : il masquait les
  œuvres et rendait les commandes introuvables.
- Parcours vérifié dans Chrome avec un acheteur jetable, effacé ensuite.

## 2026-12-15

### Peintre validé : publication directe
- `KnowledgeSheetService#submit` et `KnowledgeRoadmapService#submit` publient tout de suite le contenu d'un
  artiste validé (au lieu de l'envoyer en révision). Les contrôles de contenu restent ; une roadmap n'accepte
  que des fiches publiées. L'admin garde la suppression et les signalements ; les contenus déjà en révision
  restent dans sa file.
- Bouton « Envoyer en révision » devenu « Publier » (fr, en, de).
- Les deux fiches en révision du compte `abeljkengue@gmail.com` ont été publiées.
- Déconnexion de l'admin : retour à l'accueil du site (`authStore.logout`), plus à la page de connexion admin.
- Vérifié : un peintre validé crée fiches, œuvres, articles, soirées et actualités, même avec une session
  ouverte avant sa validation.

### 404 intermittents du frontend
- Symptôme : des sous-pages (`/fr/admin/login`, `/fr/atelier/fiches`…) répondent 404 alors que leurs fichiers existent.
  Remède immédiat : `touch YP-Frontend/next.config.ts` (redémarrage automatique du serveur de développement).
- Cause probable (non prouvée) : arrêt brutal du serveur (`kill -9`) qui laisse `.next/dev` à moitié écrit.
  `scripts/arreter.sh` arrête désormais proprement (TERM, puis KILL après 15 s) et supprime `.next/dev` quand
  le frontend est arrêté.

### Création de fiche : tous les champs obligatoires (2026-12-15)
- Frontend `components/artdashboard/FicheManager.tsx` : `missingFields()` ; les boutons « Brouillon » et « Publier »
  sont désactivés tant qu'un champ manque, et la liste des champs à compléter s'affiche sous le formulaire.
  Obligatoires : titre, question, catégorie, médium, durée (1 à 600), synthèse, titre de section, contenu,
  au moins un mot-clé, titre du devoir, 1 à 4 étapes, couleurs (au moins 1 ; au moins 2 pour un mélange).
- Frontend `messages/{fr,en,de}.json` : clés `allRequired` et `missingFields` ; `exerciseColors` n'est plus « facultatif ».
- Contrôle côté client seulement : le backend accepte toujours un brouillon incomplet par l'API.
- Vérifié : `tsc` et JSON valides. Pas essayé dans un navigateur.

### Devoirs : un par fiche, un exercice final par roadmap
- Le peintre rédige le devoir dans le formulaire de la fiche (type, titre, 1 à 4 étapes, couleurs) ; il est
  **obligatoire pour publier**. Colonnes `exercise_json` sur `knowledge_sheet` et `knowledge_roadmap`
  (migration `V8`), validation dans `ExerciseSupport`.
- Priorité pour une fiche : devoir du peintre, `devoirs.json` (clé = slug), proposition de l'IA, devoir générique.
  Pour une roadmap : champ `exercise` de la roadmap, `devoirs.json` (clé `roadmap:<slug>`), exercice composé
  à partir des fiches du parcours.
- `devoirs.json` : 52 devoirs de fiches et 42 exercices finaux (toutes les roadmaps publiées).
- Endpoints : `/api/public/knowledge/{sheets|roadmaps}/{slug}/exercise` (GET) et `.../exercise/review` (POST).
- Frontend : `ExercisePanel` sert fiches et roadmaps ; la page d'une roadmap affiche l'encart « Exercice final ».
- Pas d'écran de création de roadmap pour les peintres : l'exercice final se fournit par l'API (`exercise`).

### Crash du backend après une compilation concurrente
- Symptômes : « Not a managed type: class …Artist » au démarrage, ou démarrage réussi mais `401` +
  `WWW-Authenticate: Basic realm="Realm"` sur toutes les routes publiques.
- Cause : `target/classes` supprimé ou recréé par un `mvn clean/compile/test` (ou par l'extension Java de VS Code)
  pendant que le backend démarrait ou tournait.
- Remède : `bash scripts/demarrer.sh` (reconstruit avec `mvn clean spring-boot:run`).
- Règle pour les agents : ne pas lancer `mvn` tant qu'un backend tourne ; ne jamais interrompre `mvn test`.

### Frontend tombé (2026-12-15)
- Frontend, backend et faux kernel étaient arrêtés (processus d'arrière-plan coupés, aucune erreur dans le journal).
  Relancés avec `bash scripts/demarrer.sh` ; pages `/fr`, `/fr/atelier`, `/fr/atelier/roadmaps`, `/fr/artdashboard` en 200.
- `messages/{fr,en,de}.json` : clé `Dashboard.status.sold` ajoutée (erreur MISSING_MESSAGE sur l'espace peintre).
- Non élucidé : une requête `/fr/atelier/fiches/undefined` vue dans le journal (source du lien introuvable).

### Modération : refuser et supprimer un peintre (2026-12-15)
- Backend `AdminController` : `DELETE /api/admin/artists/{id}` (admin seulement, journalisé `ARTIST_DELETED`).
  `AdminService.deleteArtist` (une transaction) supprime d'abord les lignes qui bloquaient la suppression d'un compte
  (jetons, messages et salons de chat, notifications, abonnements, commentaires et « j'aime » dans tous les schémas),
  puis le compte (fiches, roadmaps et portefeuille partent en cascade), puis le schéma `tenant_<id>` du peintre
  (contrôlé par une expression régulière stricte).
- Frontend `admin/artists/page.tsx` (onglet « Peintres à vérifier ») : boutons « Refuser » et « Supprimer » sur chaque
  demande, et nouvelle liste « Tous les peintres » (demandes, actifs, refusés) avec « Supprimer ». Confirmation avant chaque action.
- Frontend `services/admin/artist.service.ts` : `getAllArtists`, `rejectArtist`, `deleteArtist` ; type `RegisteredArtist`.
- Vérifié : `mvn compile`, `tsc`, et suppression d'un peintre de test en attente (204, puis 404, 401 sans jeton).
  **Non essayé** : suppression d'un peintre actif avec schéma, œuvres ou messages.
- Limite : le compte et l'organisation côté kernel ne sont pas supprimés.

### Contenu de Claude Monet (2026-12-15)
- `scripts/seed-claude-monet.py` (nouveau, relançable : une 2e exécution ne crée rien) : crée par l'API, avec le compte
  `claude-monet@yowpainter.test` : 2 fiches publiées (« Peindre la lumière par touches fragmentées », « Peindre l'eau et ses
  reflets », chacune avec son devoir), 1 roadmap publiée (« Peindre la lumière comme les impressionnistes », 4 étapes qui lient
  ses fiches et des fiches existantes) et 2 articles de boutique (« Original « Brume sur le bassin » », « Reproduction « Reflets du soir » »).
- Pour illustrer les articles : 2 œuvres générées (« Brume sur le bassin », « Reflets du soir »), publiées. Ce sont des images
  abstraites générées, pas des tableaux de Monet. Textes rédigés pour l'occasion.
- « Articles » est compris comme les articles de la boutique (onglet « articles » du tableau de bord), pas comme des actualités.
- Le compte Monet est ACTIVE (le journal du 2026-12-13 le disait en attente).
- Vérifié : fiches et roadmap en PUBLISHED, articles dans l'inventaire (140000 et 14000), pages `/fr/claude-monet`,
  la roadmap et une fiche en 200. Affichage non regardé dans un navigateur.

### Recherche des peintres dans la modération (2026-12-15)
- Frontend `admin/artists/page.tsx` (onglet « Peintres à vérifier ») : recherche propre à chaque liste
  (demandes à vérifier ; « Tous les peintres »), filtre par statut (Tous, En attente, Actifs, Refusés, avec compteurs),
  compteur de résultats, tri alphabétique et pagination de 15 lignes (composant `ui/Pagination`).
- La recherche ignore la casse et les accents, et exige tous les mots saisis (nom, prénom, e-mail, identifiant) : « leonard » trouve « Léonard ».
- Le filtre et la page se remettent à zéro quand on tape ; après une suppression, la page courante est ramenée dans les limites.
- Vérifié : `tsc`, fonctions de recherche et de pagination exécutées (500 peintres = 34 pages), page en 200.
  Affichage non regardé dans un navigateur.
- Limite : `GET /api/admin/tenants` renvoie tous les peintres d'un coup et le tri, la recherche et les pages se font dans le navigateur.
  Correct pour quelques centaines de peintres ; au-delà, il faudra une pagination côté serveur.
- Non fait : la page « Organisations » (`admin/tenants`) n'a toujours pas de recherche.

## Points ouverts
- Boutique : deux commandes simultanées sur le dernier exemplaire ne sont pas protégées par un verrou.
- Boutique : un original vendu garde son article (« Rupture de stock ») mais perd son image.
- Les nouveaux libellés du panier et des « j'aime » sont en français seulement.
- Messagerie : encore visible pour un peintre en attente, blocage en écriture non vérifié.
- Le bouton 💡 (formes au hasard) fausse le contrôle automatique d'un devoir.
- `package-lock.json` (frontend) était déjà modifié avant ces travaux.

## Règles à respecter
- Ne jamais committer `.env.local` ni une clé d'API.
- Ne jamais charger les seeds sur une base de production.
- Devoir `MIX` : le premier pigment de `colors` doit être dosé plus que les autres.
  Devoir `DRAWING` ou `LINE` : `colors` contient les noms des pigments du mélangeur à utiliser.
  Devoir `LINE` : les traits ne doivent pas se croiser (ils compteraient pour un seul).

## 2026-12-23

### Résolution de la fusion backend
- Résolution des conflits de `origin/feature/comments-Tagatsing` dans
  `feat/migration-atelier`.
- Conservation du nouveau parcours KSM : inscription sans provisioning
  immédiat, statuts de provisioning préservés à la connexion, gouvernance des
  Business Actors puis des organisations.
- Conservation de la suppression définitive des peintres dans
  `AdminService.deleteArtist` et `DELETE /api/admin/artists/{id}`, avec
  journalisation d'audit. L'ancien endpoint d'approbation MFA n'est pas rétabli.
- Paiement de commande : conservation du checkout Yowyob, avec vérification de
  propriété et statut `PENDING_PAYMENT` avant d'initier le paiement.
- Fusion des tests de callback historique et des tests de checkout-session.
- Nettoyage de `.env.example` : identifiants sensibles remplacés par des champs
  à renseigner; la documentation renvoie désormais vers `.env.local`.

### Validations
- Aucun marqueur de conflit ni entrée non fusionnée ne subsiste.
- `git diff --cached --check` passe sur les fichiers résolus.
- `AdminAndBlockchainControllerHttpTest` a été adapté au flux KSM (gouvernance des
  Business Actors et organisations) et vérifie aussi la suppression auditée des
  peintres; les attentes sur l'ancien parcours MFA ont été retirées. La recherche
  dans `src/` ne trouve plus de références à ses DTOs ou endpoints supprimés.
- `mvn test` non exécuté : le backend écoute encore sur le port 8090, et les
  règles du dépôt interdisent de lancer Maven tant que le serveur tourne.

### Points restant à traiter
- Après arrêt du backend, exécuter `mvn test`, notamment les tests
  `ArtistRegistrationStatusTest` et `PaymentControllerTest`.

### Fichiers concernés
- `.env.example`, `.gitignore`, `render.yaml`
- `docs/CONFIGURATION_KERNEL_YOWPAINTER.md`
- `src/main/java/com/yowpainter/YowPainterApplication.java`
- `src/main/java/com/yowpainter/modules/admin/application/service/AdminService.java`
- `src/main/java/com/yowpainter/modules/admin/application/service/ArtistApprovalService.java`
- `src/main/java/com/yowpainter/modules/admin/infrastructure/adapter/in/web/AdminController.java`
- `src/main/java/com/yowpainter/modules/artist/domain/model/ArtistRegistrationStatus.java`
- `src/main/java/com/yowpainter/modules/auth/application/service/AuthService.java`
- `src/main/java/com/yowpainter/modules/auth/application/service/KernelArtistRegistrationService.java`
- `src/main/java/com/yowpainter/modules/auth/application/service/KernelAuthMapper.java`
- `src/main/java/com/yowpainter/modules/auth/infrastructure/adapter/in/web/dto/RegisterRequest.java`
- `src/main/java/com/yowpainter/modules/shop/application/service/KernelCommerceService.java`
- `src/main/java/com/yowpainter/modules/shop/infrastructure/adapter/in/web/ShopController.java`
- `src/test/java/com/yowpainter/modules/artist/domain/model/ArtistRegistrationStatusTest.java`
- `src/test/java/com/yowpainter/modules/admin/infrastructure/adapter/in/web/AdminAndBlockchainControllerHttpTest.java`
- `src/test/java/com/yowpainter/modules/payment/infrastructure/adapter/in/web/PaymentControllerTest.java`
- `.agents.md`

## 2026-12-23 — Organisation du dossier agents

### Tâches réalisées
- Déplacement de ce journal de `.agents.md` vers `.agents/README.md`.
- Suppression de la référence au dépôt frontend dans les repères généraux.

### Décisions et résultats
- La documentation backend est directement dans `.agents/`, sans sous-dossier
  `backend/` ou `frontend/`.

### Validations effectuées
- Vérification des chemins et de l'arborescence des deux dépôts.
- Aucune validation de code requise : cette intervention ne modifie que la
  documentation.

### Points restant à traiter
- Aucun.

### Fichiers concernés
- `.agents/README.md`

## 2026-12-23 — Test du backend fusionné

### Tâches réalisées
- Correction de l'import manquant de `KernelStatusResolver` dans `AuthService`.
- Mise à jour des tests paiement et factures pour les types de statut et DTO
  actuels.
- Remplacement du backend voisin qui occupait le port 8090, avec l'accord de
  l'utilisateur, afin de tester `YP-backend`.

### Décisions et résultats
- Le backend compilait après le correctif, mais `mvn test` termine avec
  16 échecs et 4 erreurs sur 308 tests.
- Le démarrage de `YP-backend` échoue au parsing Liquibase : le changelog
  référence `V3__new_provisioning_pipeline.sql` et
  `V4__add_kernel_payment_wallet.sql`, absents des ressources disponibles.
- Le service précédent a été arrêté; le backend fusionné ne s'est pas lancé,
  donc le port 8090 reste sans backend.

### Validations effectuées
- `mvn test` : compilation réussie après correctifs; suite en échec
  (16 échecs, 4 erreurs).
- Tentative de démarrage par `bash scripts/backend.sh` : échec avant ouverture
  du port, sur la migration Liquibase absente.
- Tests HTTP du frontend : pages testées en 200; les routes KSM et témoignages
  404 sur l'ancien backend provenaient du dépôt voisin.

### Points restant à traiter
- Restaurer les deux migrations manquantes depuis leur source correcte; ne pas
  inventer leur SQL, car elles peuvent modifier le schéma.
- Corriger les échecs et erreurs de tests, puis relancer le backend et vérifier
  l'intégration de bout en bout.

### Fichiers concernés
- `src/main/java/com/yowpainter/modules/auth/application/service/AuthService.java`
- `src/test/java/com/yowpainter/modules/payment/infrastructure/adapter/in/web/PaymentControllerTest.java`
- `src/test/java/com/yowpainter/modules/shop/infrastructure/adapter/in/web/InvoiceControllerTest.java`
- `.agents/README.md`

## 2026-12-23 — Restauration des migrations et reprise du backend

### Tâches réalisées
- Vérification de l'historique des références Liquibase : `V3` provient du
  commit `270ea12`; `V4` et le tenant `V5` ont été référencés par `6bddd29`.
  Aucun de ces commits ni aucune branche disponible ne contenait les fichiers SQL.
- Création des trois migrations additives et idempotentes, déduites des entités
  actuelles et des modifications du commit de paiement.
- Démarrage du backend `YP-backend` sur le port 8090.

### Décisions et résultats
- Liquibase a exécuté les nouvelles migrations publiques et tenant sans erreur;
  le backend répond désormais `UP`.
- Le frontend et le backend fonctionnent, mais les appels de gouvernance KSM et
  de témoignages échouent encore en 502 : le faux Kernel local ne propose pas
  les routes demandées.
- `mvn test` compile, mais reste en échec avec 16 échecs et 4 erreurs sur 308
  tests.

### Validations effectuées
- Démarrage via `bash scripts/backend.sh` : réussi; migrations publiques et
  tenant journalisées comme exécutées.
- `/api/public/health` : 200; pages `/fr`, `/fr/atelier`, `/fr/admin` et
  `/fr/admin/moderation` : 200.
- Les appels de modération et de notation échouent en 502 quand le backend
  relaie la requête au Kernel stub, lequel répond « ressource introuvable ».

### Points restant à traiter
- Ajouter au Kernel stub les routes de gouvernance et de notation nécessaires,
  ou le remplacer par un Kernel de test compatible.
- Corriger les 16 échecs et 4 erreurs du test complet.

### Fichiers concernés
- `src/main/resources/db/changelog/public/V3__new_provisioning_pipeline.sql`
- `src/main/resources/db/changelog/public/V4__add_kernel_payment_wallet.sql`
- `src/main/resources/db/changelog/tenant/V5__add_payment_order_tracking.sql`
- `.agents/README.md`
## 2026-12-23 — Organisation par sujets

Correction de la consigne précédente sur les journaux plats : les nouvelles
notes sont classées dans des dossiers par sujet sous `.agents/`, avec un
fichier homonyme au dossier. Ne pas créer de dossier de premier niveau
`frontend/` ou `backend/`. Les notes déjà présentes à la racine sont conservées
comme historique; voir [agent-docs/agent-docs.md](agent-docs/agent-docs.md).
