# Billing Frontend — Guide de test des paiements Caisse Yowyob (côté UI)

Ce document décrit comment tester, **depuis l'interface Next.js**, l'ensemble des parcours financiers intégrés à **YowYob Payment** (`/pay/checkout/{id}`) : achat d'œuvre, réservation d'événement payant, factures PDF, portefeuille artiste, abonnements et supervision administrateur.

> À lire en complément : [billing.md](billing.md) pour le détail Backend ↔ Kernel et [external-payment-integration (1).md](external-payment-integration%20(1).md) pour la spécification Caisse Yowyob.

---

## 0. État réel du câblage frontend

| Parcours | État | Détail |
|---|---|---|
| **Achat d'une œuvre** (`/checkout`) | ✅ **Opérationnel** | Crée la commande (`placeOrder`), lance `checkoutOrder()`, ouvre la popup **YowYob Payment** (`checkoutUrl`), écoute `postMessage` (`yowyob-checkout`) et vérifie côté serveur (`getPaymentStatus`) |
| **Ancienne page `/shop/checkout`** | ↪️ **Redirigée** | Redirige automatiquement vers `/checkout` |
| **Événement payant** (`TicketReservation`) | ✅ **Opérationnel** | `reserveTicket({ isPaid: true })` → `checkoutReservation()` → YowYob Payment → vérification serveur → `/tickets/{id}` |
| **Commandes impayées & Factures PDF** | ✅ **Opérationnel** | Bouton **« Payer maintenant »** sur `PENDING_PAYMENT` dans `/shop/purchases` (sans saisie Mobile Money) + téléchargement PDF authentifié (`InvoicesService.downloadPdf`) |
| **Page de retour** (`/payment/return`) | ✅ **Opérationnel** | Gère `?ref=...&type=...&checkout={sessionId}&status={PAID\|CANCELLED\|EXPIRED}` et vérifie systématiquement via `getPaymentStatus` ou `getSessionStatus` |
| **Portefeuille Artiste & Retraits** | ✅ **Opérationnel** | KPIs (`getSummary`), paiements reçus (`getReceivedPayments`), disponibilité retrait (`getWithdrawalAvailability`), flux challenge OTP (Mobile Money réservé aux retraits) |
| **Upgrade d'abonnement Artiste** | ✅ **Opérationnel** | Section **« Mon Forfait »** dans `WalletTab` (`PRO` / `ELITE`) → `checkoutUpgrade()` → YowYob Payment |
| **Dashboard Admin Paiements** | ✅ **Opérationnel** | Page `/admin/payments` : volumes, commissions, transactions avec `Sync Kernel`, wallets artistes |

> **Mode de règlement :** aucun numéro Mobile Money ni numéro de carte n'est demandé dans l'interface d'achat YowPainter. L'acheteur règle avec son **portefeuille YowYob** dans la fenêtre YowYob Payment (qui propose la recharge par Mobile Money si le solde est insuffisant).

---

## 1. Prérequis

### 1.1 Aligner frontend et backend

Le frontend choisit son backend ([apiConfig.ts](yowpainter-frontend/src/lib/apiConfig.ts)) :
- `NEXT_PUBLIC_API_URL` si défini
- sinon en dev (`npm run dev`) → `http://localhost:8090`
- sinon → `https://yowpainter-backend-lpbz.onrender.com`

Optionnel : `NEXT_PUBLIC_KERNEL_PAYMENT_ORIGIN` (par défaut `https://kernel-core-dev.yowyob.com`) pour filtrer l'origine des événements `postMessage` reçus de la popup YowYob Payment ([yowyobCheckout.ts](yowpainter-frontend/src/lib/yowyobCheckout.ts)).

### 1.2 Lancer le frontend et vérifier la compilation

```bash
cd yowpainter-frontend
npm install
npm run dev       # http://localhost:3000
# Vérification TypeScript / build :
npx tsc --noEmit && npm run build
```

---

## 2. Parcours 1 — Achat d'une œuvre (Boutique → Checkout → Facture PDF)

1. Connecté en **Acheteur (`ROLE_BUYER`)**, aller sur `/shop`.
2. Ajouter une ou plusieurs œuvres au panier (`ShopArticleCard` mémorise `artistId` et `artistSlug`).
3. Ouvrir `/cart` → **Passer à la caisse** → `/checkout`.
4. Renseigner l'**adresse de livraison** (aucun numéro Mobile Money requis : le bloc **Règlement sécurisé — YowYob Payment** explique le paiement par portefeuille SSO).
5. Cliquer sur **Confirmer** :
   - Une popup `yowyob-pay` s'ouvre immédiatement sur `checkoutUrl` (`https://kernel-core-dev.yowyob.com/pay/checkout/{sessionId}`). Si les popups sont bloquées, le navigateur redirige l'onglet courant vers `checkoutUrl`.
   - Dans YowYob Payment : l'acheteur se connecte en SSO si besoin, vérifie le nom du vendeur, le détail des articles et le total en `XAF`, choisit son portefeuille (personnel ou organisation), saisit le code de validation et clique sur **Acheter** (ou recharge d'abord son portefeuille par Mobile Money si le solde est insuffisant).
   - Dès réception du `postMessage` (`{ type: "yowyob-checkout", sessionId, status, reference }`) ou au polling de secours (toutes les 3 s), le frontend appelle `GET /api/payment/status/{orderId}` — qui relit la session sur le Kernel côté serveur avant toute confirmation.
   - En cas de panier multi-commandes ou de fermeture/annulation, chaque commande conserve son bouton **« Payer via YowYob Payment » / « Réessayer le paiement »** (une session annulée ou expirée provoque automatiquement la création d'une nouvelle session avec une nouvelle référence).
6. Une fois confirmé (`SUCCEEDED`) :
   - Aller sur `/shop/purchases` ou `/amadashboard` (onglet *Mes achats*) :
     - La commande est `PAID`.
     - Le bouton **« Facture PDF »** télécharge le PDF officiel (`Authorization: Bearer`).
     - La section **« Historique de mes paiements »** affiche `YOWYOB_PAYMENT · WALLET · SUCCEEDED`.
     - Une commande laissée `PENDING_PAYMENT` peut être réglée directement en un clic via **« Payer maintenant »**.

---

## 3. Parcours 2 — Réservation d'un événement payant

1. Connecté en acheteur (ou artiste), aller sur `/events/{id}` ou `/{slug}/events/{id}` pour un événement `PAID`.
2. Vérifier son nom et son e-mail (aucun numéro Mobile Money demandé) → cliquer sur **Payer avec YowYob Payment**.
3. Valider le règlement dans la popup YowYob Payment.
4. Après vérification serveur (`status = SUCCEEDED`), la popup se ferme automatiquement et l'utilisateur est redirigé vers `/tickets/{reservationId}`.
   > En cas de redirection dans le même onglet (en production HTTPS), `/payment/return?ref=...&type=RESERVATION&checkout={id}&status=PAID` vérifie la session côté serveur puis redirige vers le billet.

---

## 4. Parcours 3 — Dashboard Artiste : Portefeuille, Retrait & Abonnement (`/artdashboard`)

Connecté en **Artiste (`ROLE_ARTIST`, statut `ACTIVE`)**, ouvrir l'onglet **Portefeuille** (`WalletTab`) :

1. **Cartes KPIs** :
   - *Solde disponible* + statut du ledger blockchain (`blockchainFingerprint`)
   - *Revenus totaux (Net)*, *Ventes du mois*, *Forfait Actif* (`FREE` 15 %, `PRO` 10 %, `ELITE` 5 %)
2. **Historique des transactions & Paiements reçus** :
   - Mouvements wallet (`SALE`, `WITHDRAWAL`) et paiements reçus (`GET /api/payment/received`).
   - Les fonds réglés via YowYob Payment sont également crédités sur le portefeuille de l'organisation de l'artiste côté Kernel.
3. **Paramètres & Retrait (Payout)** :
   - Enregistrer le réseau (`ORANGE` / `MTN`) et le numéro Mobile Money de retrait (`POST /api/wallet/settings/payout`).
   - Le badge indique l'état réel de `GET /api/wallet/withdrawals/availability`.
   - Si `available = true` : montant → challenge OTP (`/api/wallet/withdraw/challenge`) → confirmation (`/api/wallet/withdraw`).
4. **Upgrade d'abonnement** :
   - Dans la carte **« Mon Forfait »**, cliquer sur **« Passer à PRO »** ou **« Passer à ELITE »**.
   - Cliquer sur **« Payer via YowYob Payment »** (aucun numéro Mobile Money demandé) → ouverture de la popup YowYob Payment + vérification serveur via le `referenceId` unique.
   - Dès confirmation, le forfait actif se met à jour automatiquement.

---

## 5. Parcours 4 — Supervision Administrateur (`/admin/payments` & `/admin/blockchain`)

Connecté en **Administrateur (`ROLE_ADMIN`)** :

1. Ouvrir `/admin/payments` (*Paiements & Wallets*) :
   - Consulter le volume total, revenus estimés, compteurs `SUCCEEDED / PENDING / FAILED`.
   - Cliquer sur **« Sync Kernel »** sur un paiement `PENDING` pour forcer une relecture de la session Caisse Yowyob côté Kernel.
   - Auditer tous les portefeuilles artistes (`blockchainFingerprint`, `kernelWalletId`, solde).
2. Ouvrir `/admin/blockchain` pour vérifier l'intégrité de la chaîne d'une organisation artiste.

---

## 6. Dépannage rapide

| Symptôme | Cause probable |
|---|---|
| `401` lors de la création de session côté backend | Clé `KSM_KERNEL_API_KEY` invalide/expirée ou application cliente `yowpainter-backend` non validée sur le Kernel |
| Session introuvable dans YowYob Payment (`404 CHECKOUT_NOT_FOUND`) | L'acheteur s'est connecté sur YowYob Payment dans un **autre tenant** que `KSM_KERNEL_TENANT_ID` |
| `400 CHECKOUT_INVALID` | Articles/montants invalides, devise ≠ `XAF`, ou URL `returnUrl`/`webhookUrl` non HTTPS publique (vérifier `FRONTEND_URL` et `BACKEND_URL`) |
| `422 PAYMENT_INSUFFICIENT_BALANCE` dans la popup | Solde insuffisant sur le portefeuille de l'acheteur — utiliser le bouton de recharge Mobile Money directement dans YowYob Payment |
| Popup bloquée | Le navigateur bascule automatiquement en redirection même-onglet vers `checkoutUrl` ; en HTTPS public, le retour sur `/payment/return` reprend la vérification |
| `401` sur téléchargement PDF | Vérifier que le téléchargement passe par `InvoicesService.downloadPdf()` (header `Authorization: Bearer`) |
