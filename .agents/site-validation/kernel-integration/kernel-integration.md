# Intégration du faux Kernel

## 2026-12-23 — Gouvernance et évaluations locales

### Agent
Copilot

### Sujet
Contrats du faux Kernel utilisés par l'administration et les évaluations.

### Tâches réalisées
- Ajout des listes et décisions de gouvernance pour Business Actors et
  organisations, avec contrôle du rôle administrateur.
- Ajout des réactions, commentaires et réponses; les écritures sont liées à
  l'identité authentifiée.
- Rendre les décisions de création de produits idempotentes.
- Corriger la mise à jour des notes répétées et couvrir le remplacement du
  score et du commentaire dans les tests.

### Décisions et résultats
- Les routes locales répondent aux contrats consommés par les adaptateurs
  Kernel du backend.
- L'état du faux Kernel est conservé après redémarrage dans son fichier d'état.

### Validations effectuées
- `node --test kernel-stub/server.test.js` : 3/3 réussis.
- Parcours navigateur de gouvernance : approbation du Business Actor et de
  l'organisation de Léonard de Vinci.
- Parcours API collectionneur : réaction, commentaire, réponse et nettoyage
  du commentaire de test réussis via le backend et le faux Kernel.

### Points restant à traiter
- Aucun.

### Fichiers concernés
- `../../../kernel-stub/server.js`
- `../../../kernel-stub/server.test.js`
- `../site-validation.md`
