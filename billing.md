# Billing — Workflow de paiement Caisse Yowyob et guide de test (Backend ↔ Kernel)

Ce document décrit le flux de paiement **frontend → backend → Kernel Core (`POST /api/payments/checkout-sessions`) → YowYob Payment (`/pay/checkout/{id}`)** conforme à [external-payment-integration (1).md](external-payment-integration%20(1).md), ainsi que la procédure complète pour le tester bout en bout.

> **Règles d'or de l'architecture**
> - Le frontend n'appelle **jamais** le Kernel directement : seul le backend YowPainter crée et relit les sessions de paiement avec sa clé d'application (`X-Client-Id`, `X-Api-Key`, `X-Tenant-Id`), **sans** transmettre le JWT de l'acheteur.
> - **Le prix est toujours fixé par le serveur** (`items` calculés à partir de la commande, du billet ou du forfait).
> - **L'acheteur paie avec son portefeuille YowYob** (ou le recharge par Mobile Money dans YowYob Payment si son solde est insuffisant) — **aucun numéro Mobile Money ni carte bancaire n'est saisi dans YowPainter**.
> - **Ne jamais livrer sans relecture** : les webhooks et les `postMessage` navigateur ne sont pas signés ; le backend relit toujours `GET /api/payments/checkout-sessions/{id}` et vérifie `status == PAID`, `amount`, `currency`, `reference` et `merchantOrganizationId`.

---

## 1. État actuel du câblage

| Couche | État | Détail |
|---|---|---|
| Backend ↔ Kernel (**Caisse Yowyob**) | ✅ **Opérationnel** | Création via `POST /api/payments/checkout-sessions` (API-key uniquement), relecture/vérification via `GET /api/payments/checkout-sessions/{id}`, webhook `POST /api/payment/webhook` (et `/api/payment/callback` rétrocompatible) |
| Frontend → Backend (**boutique**) | ✅ **Câblé** | `/checkout` et `/shop/purchases` créent la session et ouvrent `checkoutUrl` (popup `yowyob-pay` ou redirection) + écoute `postMessage` (`yowyob-checkout`) + vérification serveur |
| Frontend → Backend (**événements**) | ✅ **Câblé** | `TicketReservation` réserve et déclenche `checkoutReservation()` → YowYob Payment → `/tickets/{id}` |
| Frontend → Backend (**abonnements**) | ✅ **Câblé** | `WalletTab` (dashboard artiste) déclenche `checkoutUpgrade()` (`PRO` / `ELITE`) → YowYob Payment |
| Factures & PDF | ✅ **Opérationnel** | Génération automatique après vérification `PAID`, balayage multi-tenant + téléchargement PDF 1.4 avec Bearer token |
| Retrait (payout artiste) | 🔄 **Intégré Kernel** | Délégué à `/api/payments/withdrawals/availability` + `/api/payments/wallets/{walletId}/withdrawals/challenge` + `.../withdrawals` (MyCoolPay géré côté Kernel) |
| Audit Admin | ✅ **Opérationnel** | `/api/admin/payments`, `/api/admin/payments/wallets`, `/api/admin/payments/kernel-orders`, `/api/admin/payments/{ref}/refresh` |

---

## 2. Vue d'ensemble du flux

```mermaid
sequenceDiagram
    participant B as Acheteur (Frontend)
    participant Y as YowPainter Backend :8090
    participant K as Kernel Core (/api/payments/checkout-sessions)
    participant P as YowYob Payment (/pay/checkout/{id})

    B->>Y: 1. POST /api/shop/v1/public/{artistSlug}/orders
    Y-->>B: Order PENDING_PAYMENT

    B->>Y: 2. POST /api/shop/orders/{id}/checkout
    Y->>Y: Payment PENDING + reference idempotente (rotation si FAILED/CANCELLED/EXPIRED)
    Y->>K: 3. POST /api/payments/checkout-sessions (X-Client-Id, X-Api-Key, X-Tenant-Id)
    Note over Y,K: Body: merchantOrganizationId, items[], currency="XAF", reference, returnUrl*, webhookUrl*
    K-->>Y: 201 { session: { id, status: "OPEN", amount, currency, expiresAt }, checkoutUrl }
    Y-->>B: { sessionId, checkoutSessionId, checkoutUrl, redirectUrl, referenceId, reference, status, expiresAt }

    B->>P: 4. Ouverture checkoutUrl (popup "yowyob-pay" ou redirection)
    Note over B,P: Connexion SSO si besoin (même tenant), choix du portefeuille, code de validation
    P->>K: 5. Transfert portefeuille acheteur -> portefeuille organisation vendeuse

    K-->>Y: 6a. POST /api/payment/webhook { event, sessionId, status, reference, occurredAt } (si HTTPS public)
    P-->>B: 6b. postMessage { type: "yowyob-checkout", sessionId, status, reference } ou retour returnUrl?checkout={id}&status={...}

    B->>Y: 7. GET /api/payment/status/{referenceId} (ou GET /api/payment/sessions/{sessionId}/status)
    Y->>K: 8. GET /api/payments/checkout-sessions/{sessionId} (X-Client-Id, X-Api-Key, X-Tenant-Id)
    Note over Y,K: Vérification stricte : status=="PAID", amount, currency=="XAF", reference, merchantOrganizationId
    K-->>Y: SessionResponse { status: "PAID", amount, currency, reference, merchantOrganizationId, transactionId }
    Y->>Y: 9. Order/Résa/Abonnement confirmé + facture PDF + crédit wallet miroir + ancrage blockchain
    Y-->>B: status=SUCCEEDED → l'UI confirme et redirige
```

> `*` **`returnUrl` et `webhookUrl` en local vs production** : le Kernel exige des adresses **HTTPS publiques** (nom de domaine, pas d'IP ni de `localhost`). Le backend omet donc automatiquement `returnUrl` et `webhookUrl` lorsque `FRONTEND_URL` ou `BACKEND_URL` pointe vers `http://localhost:...` afin d'éviter `400 CHECKOUT_INVALID`. En local, la détection repose sur le polling (`GET /api/payment/status/{ref}`) et le rattrapage périodique (`PaymentPollingService`, toutes les 5 min).

### Règles d'idempotence et d'expiration (30 minutes)

- Chaque achat reçoit une référence stable (`yowpainter-order-<uuid>`, `yowpainter-reservation-<uuid>`, `yowpainter-subscription-<uuid>`).
- Relancer le checkout tant que la session est `OPEN` renvoie la **même session** côté Kernel.
- Une session `CANCELLED` ou `EXPIRED` reste définitivement close : si l'utilisateur relance le paiement après un échec, une annulation ou une expiration, `PaymentService` génère automatiquement une **nouvelle référence** (`...-<timestamp>`) et ouvre une session neuve.

### Contrôle de sécurité (Section 4 de la spécification)

`POST /api/payment/webhook` et `POST /api/payment/callback` sont **publics** (`permitAll`) et non signés. Leur contenu **n'est jamais utilisé comme preuve de paiement** :
- Le backend relit toujours `GET /api/payments/checkout-sessions/{sessionId}` auprès du Kernel avec sa clé d'application.
- Si la session est encore `OPEN`, un webhook forgé `"PAID"` est **ignoré** (le paiement reste `PENDING`, sans livraison ni échec abusif).
- Avant toute livraison, le backend refuse et passe en `FAILED (VERIFICATION_FAILED)` si `amount`, `currency`, `reference` ou `merchantOrganizationId` divergent.
- Si la session est `CANCELLED` ou `EXPIRED`, le paiement local passe en `FAILED` avec `failureReason = CANCELLED | EXPIRED`.

---

## 3. Prérequis

### 3.1 Configuration backend (`.env.local`)

```bash
# Kernel Core
KSM_KERNEL_BASE_URL=https://kernel-core-dev.yowyob.com/kernel-api
KSM_KERNEL_JWK_SET_URI=https://kernel-core-dev.yowyob.com/kernel-api/.well-known/jwks.json
KSM_KERNEL_CLIENT_ID=<votre client id valide>
KSM_KERNEL_API_KEY=<votre api key active>
KSM_KERNEL_TENANT_ID=<tenant partagé avec YowYob Payment>
KSM_KERNEL_DEFAULT_CURRENCY=XAF

# Optionnel : organisation plateforme qui encaisse les abonnements PRO / ELITE
# (si absent, fallback sur l'organisation de l'artiste)
KSM_KERNEL_PLATFORM_ORGANIZATION_ID=<uuid organisation YowPainter>

# URLs : omises du payload checkout si http/localhost ; activent returnUrl & webhookUrl en HTTPS public
FRONTEND_URL=http://localhost:3000
BACKEND_URL=http://localhost:8090
PORT=8090
```

> **Important (tenant SSO) :** `KSM_KERNEL_TENANT_ID` doit correspondre au tenant dans lequel l'acheteur se connecte sur YowYob Payment ; sinon la session lui apparaîtra introuvable (`404 CHECKOUT_NOT_FOUND`). L'application cliente (`KSM_KERNEL_CLIENT_ID` / `KSM_KERNEL_API_KEY`) doit également être **validée** côté Kernel (sinon `401`).

### 3.2 Migrations Liquibase

Exécutées automatiquement au démarrage et lors du provisioning d'un tenant :
- Schéma `public` : `V1__initial_schema.sql` … `V4__add_kernel_payment_wallet.sql` (`kernel_wallet_id`, `kernel_transaction_id`, `status`).
- Schéma `tenant_<orgId>` : `V1__tenant_schema.sql` … `V5__add_payment_order_tracking.sql` (`checkout_session_id`, `failure_reason`, `pending_plan`, `pending_reference_id`).

---

## 4. Tester par API (cURL / Swagger)

Swagger backend : `http://localhost:8090/swagger-ui.html`  
Swagger kernel : `https://kernel-core-dev.yowyob.com/swagger-ui/index.html`

### 4.1 S'authentifier (acheteur, artiste, admin)

```bash
TOKEN=$(curl -s -X POST http://localhost:8090/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"acheteur@example.com","password":"<mot de passe>"}' \
  | jq -r '.accessToken')
```

### 4.2 Passer commande et créer une session Caisse Yowyob (Boutique)

```bash
# 1. Créer la commande (accepte artistSlug ou artistId)
ORDER_ID=$(curl -s -X POST "http://localhost:8090/api/shop/v1/public/<artist-slug>/orders" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productId":"<product-uuid>","quantity":1,"shippingAddress":"Douala, Cameroun"}' \
  | jq -r '.id')

# 2. Initier la session YowYob Payment (aucun numéro Mobile Money requis)
curl -s -X POST "http://localhost:8090/api/shop/orders/$ORDER_ID/checkout" \
  -H "Authorization: Bearer $TOKEN" | jq
```

Réponse attendue :
```json
{
  "paymentId": "<uuid du Payment local>",
  "referenceId": "<orderId>",
  "sessionId": "<uuid de la session Kernel>",
  "checkoutSessionId": "<uuid de la session Kernel>",
  "paymentReference": "<uuid de la session Kernel>",
  "reference": "yowpainter-order-<orderId>",
  "status": "OPEN",
  "checkoutUrl": "https://kernel-core-dev.yowyob.com/pay/checkout/<sessionId>",
  "redirectUrl": "https://kernel-core-dev.yowyob.com/pay/checkout/<sessionId>",
  "expiresAt": "2026-12-13T09:30:00Z"
}
```

> Ouvrir `checkoutUrl` dans un navigateur, se connecter en SSO si nécessaire, choisir son portefeuille (ou recharger par Mobile Money si solde insuffisant) et confirmer avec le code de validation.

### 4.3 Autres parcours de paiement

```bash
# Billet d'événement payant (BUYER ou ARTIST)
curl -s -X POST "http://localhost:8090/api/events/reservations/<reservation-id>/checkout" \
  -H "Authorization: Bearer $TOKEN" | jq

# Abonnement artiste PRO / ELITE (ARTIST) -> renvoie referenceId, sessionId et checkoutUrl
curl -s -X POST "http://localhost:8090/api/subscription/upgrade/checkout?plan=PRO" \
  -H "Authorization: Bearer $ARTIST_TOKEN" | jq
```

### 4.4 Vérifier le statut, tester le webhook et récupérer la facture PDF

```bash
# 1. Vérifier par referenceId (relit GET /api/payments/checkout-sessions/{sessionId} côté Kernel)
curl -s "http://localhost:8090/api/payment/status/$ORDER_ID" \
  -H "Authorization: Bearer $TOKEN" | jq

# 2. Ou vérifier directement par sessionId (utile au retour returnUrl?checkout=<sessionId>)
curl -s "http://localhost:8090/api/payment/sessions/<sessionId>/status" \
  -H "Authorization: Bearer $TOKEN" | jq

# 3. Tester le webhook (et la protection anti-usurpation)
#    Si la session est encore OPEN sur le Kernel, le paiement reste PENDING (aucune livraison).
#    Si la session est PAID et conforme, la commande passe PAID et la facture est émise.
curl -s -X POST "http://localhost:8090/api/payment/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event": "checkout.session.paid",
    "sessionId": "<sessionId>",
    "status": "PAID",
    "reference": "yowpainter-order-<orderId>",
    "occurredAt": "2026-12-13T09:05:00Z"
  }' | jq

# 4. Détails, historique acheteur et facture PDF authentifiée
curl -s "http://localhost:8090/api/payment/$ORDER_ID" -H "Authorization: Bearer $TOKEN" | jq
curl -s "http://localhost:8090/api/payment/history" -H "Authorization: Bearer $TOKEN" | jq
curl -s "http://localhost:8090/api/invoices/my-purchases" -H "Authorization: Bearer $TOKEN" | jq
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8090/api/invoices/<invoiceNumber>/pdf" -o facture.pdf
```

### 4.5 Portefeuille & retraits artiste

```bash
# Synthèse financière (solde miroir, revenus totaux, ventes du mois, paramètres)
curl -s http://localhost:8090/api/wallet/summary -H "Authorization: Bearer $ARTIST_TOKEN" | jq
curl -s http://localhost:8090/api/wallet/transactions -H "Authorization: Bearer $ARTIST_TOKEN" | jq
curl -s http://localhost:8090/api/payment/received -H "Authorization: Bearer $ARTIST_TOKEN" | jq

# Vérifier si le canal de décaissement Kernel est actif (/api/payments/withdrawals/availability)
curl -s http://localhost:8090/api/wallet/withdrawals/availability -H "Authorization: Bearer $ARTIST_TOKEN" | jq

# Flux de retrait en 2 étapes (Mobile Money côté Kernel, si available=true)
curl -s -X POST "http://localhost:8090/api/wallet/withdraw/challenge?amount=5000&phoneNumber=690000001" \
  -H "Authorization: Bearer $ARTIST_TOKEN" | jq
curl -s -X POST "http://localhost:8090/api/wallet/withdraw?amount=5000&challengeToken=<tok>&code=<code>" \
  -H "Authorization: Bearer $ARTIST_TOKEN" | jq
```

### 4.6 Supervision & Audit Admin

```bash
# Paiements plateforme & volumes
curl -s http://localhost:8090/api/admin/payments -H "Authorization: Bearer $ADMIN_TOKEN" | jq

# Liste des portefeuilles artistes
curl -s http://localhost:8090/api/admin/payments/wallets -H "Authorization: Bearer $ADMIN_TOKEN" | jq

# Resynchronisation forcée d'un paiement PENDING (relit la session Kernel)
curl -s -X POST "http://localhost:8090/api/admin/payments/$ORDER_ID/refresh" -H "Authorization: Bearer $ADMIN_TOKEN" | jq

# Audit blockchain
curl -s "http://localhost:8090/api/admin/blockchain/transactions?organizationId=<org-id>&chainCode=COMOPS_MAIN" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq
```

---

## 5. Tests automatisés Backend

Exécuter la suite unitaire complète du module paiement / boutique / événements / facturation / abonnements :

```bash
mvn -o test -Dtest=PaymentServiceTest,PaymentControllerTest,PayoutServiceTest,SubscriptionServiceTest,ShopServiceTest,InvoiceServiceTest,EventServiceTest
```

Couverture principale (**60 tests**) :
- `PaymentServiceTest` (**18 tests**) : création de session Caisse Yowyob (`items`, `XAF`, `merchantOrganizationId`, URLs HTTPS publiques), omission `returnUrl`/`webhookUrl` sur `localhost`, rotation de référence sur session `EXPIRED`/`FAILED`, `platformOrganizationId` pour abonnements, webhook vérifié par relecture Kernel, rejet des webhooks forgés (`OPEN`), détection de divergence `amount` / `merchantOrganizationId`, gestion `CANCELLED`, lecture par `sessionId`, compatibilité legacy.
- `PaymentControllerTest` (**3 tests**) : endpoint `POST /api/payment/webhook`, compatibilité checkout sur `POST /api/payment/callback`, `GET /api/payment/sessions/{sessionId}/status`.
- `PayoutServiceTest` (**3 tests**), `SubscriptionServiceTest` (**3 tests**), `ShopServiceTest` (**5 tests**), `InvoiceServiceTest` (**1 test**), `EventServiceTest` (**27 tests**).
