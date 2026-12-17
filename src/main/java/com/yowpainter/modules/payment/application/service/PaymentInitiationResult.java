package com.yowpainter.modules.payment.application.service;

import java.time.Instant;
import java.util.UUID;

/**
 * Resultat d'une initiation de paiement (Caisse Yowyob — Checkout Session).
 *
 * @param paymentId         identifiant de la ligne de paiement locale
 * @param referenceId       identifiant metier (commande, reservation ou abonnement)
 * @param checkoutSessionId identifiant de la session de caisse cote Kernel
 * @param kernelOrderId     identifiant kernel (alias string de checkoutSessionId pour compatibilite)
 * @param status            statut renvoye par le kernel (ex: OPEN, PAID)
 * @param checkoutUrl       URL YowYob Payment (/pay/checkout/{id}) a ouvrir en popup ou redirection
 * @param reference         reference idempotente transmise au kernel
 * @param expiresAt         date d'expiration de la session (30 min par defaut)
 */
public record PaymentInitiationResult(
        UUID paymentId,
        UUID referenceId,
        UUID checkoutSessionId,
        String kernelOrderId,
        String status,
        String checkoutUrl,
        String reference,
        Instant expiresAt
) {
    public PaymentInitiationResult(UUID paymentId, UUID referenceId, String kernelOrderId, String status, String redirectUrl) {
        this(paymentId, referenceId, null, kernelOrderId, status, redirectUrl, null, null);
    }

    public PaymentInitiationResult(UUID paymentId, String kernelOrderId, String status, String redirectUrl) {
        this(paymentId, null, null, kernelOrderId, status, redirectUrl, null, null);
    }

    /** Alias retrocompatible pour les consommateurs lisant {@code redirectUrl()}. */
    public String redirectUrl() {
        return checkoutUrl;
    }
}
