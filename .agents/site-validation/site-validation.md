# Journal de validation du site

## 2026-12-23 — Réparations et validation locale

### Agent
Copilot

### Sujet
Validation de l'intégration Kernel, du démarrage backend et des données locales.

### Tâches réalisées
- Complétion du faux Kernel pour la gouvernance des Business Actors et
  organisations, ainsi que les notes, réactions, commentaires et réponses.
- Protection du polling des paiements jusqu'à `ApplicationReadyEvent`; une
  erreur de migration tenant interrompt maintenant explicitement le démarrage.
- Démarrage des services locaux et chargement des données de démonstration.
- Utilisation des deux étapes documentées pour les données : création des
  comptes de peintres locaux, puis exécution de `scripts/seed-contenu.py`.
- Connexion admin et approbation de Léonard de Vinci dans le Kernel et dans
  l'application locale.
- Correction de l'upsert des notes répétées dans le faux Kernel.

### Décisions et résultats
- La première exécution de `seed-contenu.py` a révélé que son auteur
  `leonard-de-vinci` n'existait pas encore dans la base. Après création des
  comptes de démonstration documentés, le script s'est terminé sans erreur.
- Les œuvres, articles, événements et actualités de démonstration sont
  disponibles; les pages publiques affichent les données.
- L'approbation d'un Business Actor puis de son organisation met à jour les
  statuts Kernel et locaux et active son espace.
- Les services restent lancés sur les ports locaux 3000 (frontend), 8080
  (faux Kernel) et 8090 (backend), avec PostgreSQL et Redis.

### Validations effectuées
- `mvn test` : 309 tests, 0 échec, 0 erreur.
- `mvn -Dtest=TenantBootstrapperTest,PaymentPollingServiceTest test` :
  2 tests ciblés réussis après l'ajout du test d'échec de migration.
- `node --test kernel-stub/server.test.js` : 3 tests réussis, y compris
  l'idempotence de la mise à jour d'une note.
- `scripts/demarrer.sh` : démarrage réussi et contrôles HTTP des pages
  `/fr`, `/fr/atelier`, `/fr/login`, `/fr/register` et `/fr/admin/login`.
- Parcours navigateur : galerie, boutique, événements, connexion admin,
  approbation d'un Business Actor et approbation de son organisation.
- Parcours API authentifié collectionneur : réaction, création/listage de
  commentaire et réponse, puis suppression du commentaire de test.
- Les journaux backend confirment la fin des migrations tenant; aucune erreur
  de démarrage du polling n'a été relevée.

### Points restant à traiter
- Huit autres comptes de démonstration restent en attente de gouvernance,
  conformément à leur usage de test.
- Aucun correctif backend restant identifié.

### Fichiers concernés
- `kernel-stub/server.js`
- `kernel-stub/server.test.js`
- `src/main/java/com/yowpainter/config/PendingArtistGuard.java`
- `src/main/java/com/yowpainter/modules/auth/application/service/AuthService.java`
- `src/main/java/com/yowpainter/modules/payment/application/service/PaymentPollingService.java`
- `src/main/java/com/yowpainter/shared/tenant/TenantBootstrapper.java`
- `src/test/java/com/yowpainter/modules/payment/application/service/PaymentPollingServiceTest.java`
- `src/test/java/com/yowpainter/shared/tenant/TenantBootstrapperTest.java`
- `atelier.md`
- `.agents/README.md`
- `.agents/agent-docs/agent-docs.md`
- `.agents/site-validation/site-validation.md`

## 2026-12-23 — Suivi du journal de démarrage (2)

Un ancien journal a confirmé la course que corrige la garde du polling :
une requête de paiement s'est exécutée juste avant la fin des migrations
tenant et a manqué `checkout_session_id`. Après le correctif, les quatre
tables `payment` présentes (schéma public et trois tenants) possèdent cette
colonne, le journal courant est sans cette erreur et les trois services
répondent HTTP 200. Le détail est dans
[startup/startup.md](startup/startup.md).
