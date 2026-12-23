# Démarrage et migrations tenant

## 2026-12-23 — Ordre de démarrage du polling

### Agent
Copilot

### Sujet
Coordination des migrations tenant et du polling des paiements.

### Tâches réalisées
- Le polling des paiements attend désormais `ApplicationReadyEvent`, donc
  l'initialisation des schémas tenant est terminée avant son premier passage.
- `TenantBootstrapper` remonte les erreurs de migration au démarrage au lieu
  de les journaliser puis de poursuivre.
- Ajout d'un test ciblé sur la garde de démarrage du polling.

### Décisions et résultats
- Un échec de migration empêche maintenant un démarrage considéré à tort comme
  réussi.
- Le backend local a démarré après la migration des tenants et le parcours
  d'approbation a activé le schéma de Léonard de Vinci.

### Validations effectuées
- Suite Maven complète : 309 tests réussis, aucun échec ni erreur.
- Tests ciblés du bootstrap tenant et du polling : 2 tests réussis.
- Journal backend : migrations tenant terminées, aucune erreur du polling
  relevée pendant le démarrage.

### Points restant à traiter
- Aucun.

### Fichiers concernés
- `../../../src/main/java/com/yowpainter/modules/payment/application/service/PaymentPollingService.java`
- `../../../src/main/java/com/yowpainter/shared/tenant/TenantBootstrapper.java`
- `../../../src/test/java/com/yowpainter/modules/payment/application/service/PaymentPollingServiceTest.java`
- `../../../src/test/java/com/yowpainter/shared/tenant/TenantBootstrapperTest.java`

## 2026-12-23 — Contrôle d'un journal antérieur (2)

### Agent
Copilot

### Sujet
Vérification de la course entre le polling et la migration tenant.

### Tâches réalisées
- Analyse d'un ancien journal de démarrage signalé après la validation.
- Contrôle de la colonne `checkout_session_id` dans tous les schémas de paiement.

### Décisions et résultats
- L'ancien processus a tenté le polling avant la fin des migrations tenant et a
  rencontré une colonne `checkout_session_id` absente; la migration s'est
  terminée juste après. Sa sortie Maven 143 correspond à un arrêt par signal.
- Après l'ajout de la garde `ApplicationReadyEvent`, le journal du démarrage
  courant ne contient plus cette erreur. La colonne est présente dans
  `public` et les trois schémas tenant inspectés.

### Validations effectuées
- Frontend, backend et faux Kernel : HTTP 200 après le démarrage courant.
- Requête PostgreSQL en lecture seule : `checkout_session_id` présente dans
  chaque table `payment` trouvée.

### Points restant à traiter
- Aucun pour cette course de démarrage.

### Fichiers concernés
- `../../../src/main/java/com/yowpainter/modules/payment/application/service/PaymentPollingService.java`
- `../../../src/main/java/com/yowpainter/shared/tenant/TenantBootstrapper.java`
