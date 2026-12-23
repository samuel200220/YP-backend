
# YowPainter Backend API 🎨

Une plateforme SaaS multi-tenant moderne conçue pour les artistes et les collectionneurs d'art. Le backend gère l'isolation complète des données pour chaque artiste (tenant) tout en offrant une expérience fluide pour les acheteurs sur le schéma public.

## 🚀 Stack Technique

Le projet a été récemment modernisé vers les standards les plus récents :

*   **Framework** : Spring Boot 4.0.0 (basé sur Spring Framework 7.0)
*   **Base de Données** : PostgreSQL 18.0
*   **Multi-Tenancy** : Isolation par schéma (Schema-per-tenant) via Hibernate 6
*   **Sécurité** : Spring Security 7.0 avec Authentification JWT (Stateless)
*   **Paiements** : Encaissement **délégué à la Caisse Yowyob (YowYob Payment)** via les Checkout Sessions du Kernel Core (`/api/payments/checkout-sessions`, règlement par portefeuille en SSO). Le backend n'intègre aucun PSP en direct.
*   **Migrations** : Liquibase (gestion automatique des schémas public et artistes)
*   **Documentation** : OpenAPI 3 / Swagger UI (SpringDoc v3)
*   **E-mails** : Spring Boot Mail (pour la récupération de mot de passe)
*   **Utilitaires** : Lombok, Jakarta Validation

## 🏗️ Architecture du Projet

Le backend de YowPainter suit une **Architecture Hexagonale (Ports & Adapters)** couplée à une approche **modulaire**. Cette structure assure une séparation stricte entre la logique métier pure (le domaine) et les détails techniques (bases de données, frameworks web, services tiers).

### 🌌 Avantages de cette architecture
1. **Indépendance des Frameworks** : Le cœur de l'application (le Domaine) ne dépend d'aucune bibliothèque externe ni du framework Spring Boot.
2. **Facilité de Test** : La logique métier peut être testée unitairement de manière extrêmement simple et rapide en simulant (mockant) ou en implémentant de simples doublons (stubs) pour les ports de sortie.
3. **Flexibilité et Évolutivité** : Remplacer un composant technique (ex: changer de base de données, ou brancher un nouvel endpoint de paiement du Kernel) se fait simplement en implémentant un nouvel adaptateur sans altérer la logique métier centrale.

---

### 🎨 Schéma de l'Architecture

```mermaid
flowchart TB
    subgraph Infrastructure [Couche Infrastructure (Adapters)]
        direction TB
        in_rest[REST Controllers / DTOs]
        in_ws[WebSocket Endpoints]
        out_jpa[JPA Repositories]
        out_client[Kernel Core API Client <br> (billing, wallet, blockchain)]
        out_mail[Email Sender API Implementation]
    end

    subgraph Application [Couche Application (Use Cases)]
        services[Application Services <br> (Orchestration des flux métier)]
    end

    subgraph Domain [Couche Domaine (Cœur Métier)]
        direction TB
        ports_out[Ports de sortie / Outbound Ports <br> (Interfaces: AppUserRepositoryPort, etc.)]
        models[Modèles de Domaine & Règles Métier <br> (AppUser, Artwork, Payment...)]
    end

    in_rest & in_ws -->|Invoquent| services
    services -->|Coordonne| models
    services -->|Utilise| ports_out
    out_jpa -.->|Implémente| ports_out
    out_client -.->|Implémente| ports_out
    out_mail -.->|Implémente| ports_out

    style Domain fill:#e1f5fe,stroke:#0288d1,stroke-width:2px
    style Application fill:#efebe9,stroke:#5d4037,stroke-width:2px
    style Infrastructure fill:#efe8e9,stroke:#b00020,stroke-width:2px
```

### 📂 Structure Modulaire des Packages

Le code est structuré en **modules verticaux** autonomes (ex: `auth`, `payment`, `artwork`, `artist`, etc.) situés sous `com.yowpainter.modules`. 
Chaque module respecte scrupuleusement le découpage hexagonal suivant :

```text
com.yowpainter.modules.<nom-du-module>/
├── domain/                         # Couche Domaine (Cœur Métier)
│   ├── model/                      # Entités pures et objets de valeur (ex: AppUser)
│   └── port/                       # Interfaces définissant les besoins du domaine
│       └── out/                    # Ports de sortie (Interfaces de dépôts, ex: AppUserRepositoryPort)
│
├── application/                    # Couche Application (Orchestration)
│   └── service/                    # Services applicatifs (ex: AuthService, coordinateur des cas d'utilisation)
│
└── infrastructure/                 # Couche Infrastructure (Adapters)
    └── adapter/                    # Implémentations concrètes des interactions externes
        ├── in/                     # Adaptateurs d'entrée (Driving Adapters: REST controllers, DTOs, WebSockets)
        └── out/                    # Adaptateurs de sortie (Driven Adapters: persistence JPA, clients HTTP tiers)
            └── persistence/        # Implémentations concrètes des ports de sortie JPA (ex: AppUserRepositoryRepositoryAdapter)
```

## ✨ Fonctionnalités Clés

### 🔐 Authentification & Sécurité
*   **Inscription & Connexion** : Support des rôles ARTISTE, ACHETEUR et ADMIN.
*   **Multi-Tenant Provisioning** : Chaque nouvel artiste reçoit automatiquement son propre schéma de base de données isolé.
*   **Réinitialisation de mot de passe** : Système complet par jeton UUID envoyé par e-mail sécurisé.

### 💰 Système de Paiement (Caisse Yowyob — YowYob Payment)

Le backend **n'intègre aucun fournisseur de paiement en direct**. L'encaissement passe par les **Checkout Sessions** du Kernel Core (`POST /api/payments/checkout-sessions`, voir [billing.md](billing.md) et [billing_front.md](billing_front.md)) : l'acheteur règle avec son portefeuille sur **YowYob Payment** (`/pay/checkout/{id}`), et les fonds sont transférés vers le portefeuille de l'organisation vendeuse.

*   **Initiation** : `POST /api/payments/checkout-sessions` (authentification serveur-à-serveur par clé d'API), avec `merchantOrganizationId`, `items`, `currency: "XAF"` et une **référence idempotente** (automatiquement renouvelée si une session précédente a expiré ou été annulée).
*   **Boutique (Shop)** : Paiement des commandes d'articles d'art (`POST /api/shop/orders/{id}/checkout`).
*   **Événements** : Réservation et paiement de billets (`POST /api/events/reservations/{id}/checkout`).
*   **Abonnements** : Paiement des forfaits artistes (`POST /api/subscription/upgrade/checkout`).
*   **Webhooks & vérification** : `POST /api/payment/webhook` (et `/api/payment/callback` rétrocompatible) reçoit les notifications du kernel (`checkout.session.paid`, `checkout.session.cancelled`). ⚠️ Ces endpoints sont **publics et non signés** : le backend relit systématiquement `GET /api/payments/checkout-sessions/{id}` et vérifie `status == PAID`, `amount`, `currency`, `reference` et `merchantOrganizationId` avant toute livraison.
*   **Rattrapage** : un scheduler (`PaymentPollingService`) relit périodiquement les sessions restées `PENDING`.
*   **Retraits (payout)** : délégués au module wallet/withdrawals du Kernel (`/api/payments/withdrawals/availability`, challenge OTP + retrait Mobile Money).

### 🎨 Gestion Artistique
*   **Artwork** : Gestion des collections et des images d'œuvres.
*   **Artiste** : Profil personnalisable avec slug unique (utilisé comme identifiant de tenant).
*   **Recherche** : Système de recherche global et filtré.

### 🔔 Notifications & Abonnements
*   **Alertes** : Système de notification interne pour les nouvelles commandes ou réservations.
*   **Abonnements** : Gestion des abonnés aux profils d'artistes.

### 💬 Messagerie en Temps Réel (WebSockets)
L'application utilise le protocole STOMP sur WebSockets pour le chat instantané.
*   **Endpoint de connexion** : `/ws` (Support SockJS activé).
*   **Authentification** : Envoyer le token JWT dans le header `Authorization: Bearer <token>` lors de la connexion STOMP.
*   **Destination d'envoi** : `/app/chat`
*   **Abonnement réception** : `/user/queue/messages` (pour les messages privés).
*   **Payload (JSON)** : Contient `senderId`, `recipientId`, `content` et `timestamp`.

## ⚙️ Configuration & Installation

### Prérequis
*   Java 17 ou supérieur
*   Maven 3.9+
*   PostgreSQL 18

### Configuration (`src/main/resources/application.yml`)
Vous devez configurer les variables suivantes :

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/nom_votre_db
    username: votre_user
    password: votre_password
  mail:
    host: smtp.votre_fournisseur.com
    username: votre_email@exemple.com
    password: votre_mot_de_passe_app

jwt:
  secret: votre_cle_secrete_de_32_caracteres_minimum

ksm:
  kernel:
    base-url: https://kernel-core-dev.yowyob.com
    client-id: votre_client_id
    api-key: votre_api_key
    tenant-id: votre_tenant_id

app:
  frontend-url: http://localhost:3000
  # URL publique HTTPS du backend : active webhookUrl (/api/payment/webhook) en prod.
  backend-url: http://localhost:8090
  payment:
    # Optionnel : organisation plateforme encaissant les abonnements PRO / ELITE
    platform-organization-id: ${KSM_KERNEL_PLATFORM_ORGANIZATION_ID:}
```

> Aucun identifiant PSP n'est configuré ici : les secrets des fournisseurs de paiement vivent **dans le kernel**, jamais dans YowPainter.

### Lancement en local

Prérequis en plus : Docker, Node.js 20+, le dépôt `YP-Frontend` placé à côté de `YP-backend`,
et `.env.local` (copie de `.env.example`).

```bash
bash scripts/demarrer.sh   # base, Redis, faux kernel, backend, frontend (1 à 2 minutes)
bash scripts/arreter.sh    # libérer les ports 3000, 8080 et 8090 (la base et Redis restent allumés)
bash scripts/arreter.sh --tout   # arrêter aussi la base et Redis (données conservées)
```

`demarrer.sh` arrête d'abord ce qui tourne sur les ports 3000, 8080 et 8090, puis lance les services
en arrière-plan (journaux dans `/tmp/yowpainter-logs`). Pour voir le backend dans son terminal :
`bash scripts/backend.sh`.

Si le backend plante au démarrage (« Not a managed type ») ou répond `401` partout, `target/classes` a été
modifié pendant son démarrage : `bash scripts/demarrer.sh` le reconstruit proprement. Ne lancez pas `mvn` tant
que le backend tourne.

Si des pages du frontend répondent 404 alors que leurs fichiers existent, le serveur de développement a
démarré avec un état incomplet : `touch ../YP-Frontend/next.config.ts` le redémarre tout seul.

Les scripts utilisent `docker start` sur les conteneurs existants : le nom `yowpainter_redis` peut
déjà appartenir à un autre projet Compose, et `docker compose up` échoue alors sur ce conflit.

### Réglages de `.env.local`

| Variable | Effet |
|---|---|
| `KSM_KERNEL_AUTO_PROVISION_ARTISTS=false` | Chaque nouveau peintre attend la validation de l'administrateur |
| `GEMINI_API_KEY` | Correction des devoirs par Gemini (palier gratuit, clé sur https://aistudio.google.com/apikey) |
| `ANTHROPIC_API_KEY` ou `ATELIER_AI_ENABLED=true` | Correction par Claude (payante) |

Sans clé, les devoirs sont contrôlés automatiquement. Avec le palier gratuit de Gemini, Google peut
utiliser les contenus envoyés (dessins, textes des fiches) pour améliorer ses produits.

### Données de démonstration

```bash
bash scripts/seed-test-data.sh            # peintres, fiches et roadmaps de base
node scripts/seed-pending-painters.mjs    # peintres en attente de validation
python3 scripts/seed-contenu.py           # 50 fiches, boutique, soirées, actualités (Pillow requis)
```

Le détail des modifications récentes est dans [.agents.md](.agents.md).

## 📖 API Documentation
Une fois l'application lancée, la documentation interactive Swagger est accessible à l'adresse :
`http://localhost:8090/swagger-ui.html`

---
*YowPainter - Propulsant la nouvelle génération d'artistes.*
