package com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto;

import lombok.Builder;

import java.util.UUID;

/**
 * État complet du parcours de provisioning de l'artiste connecté, consommé par le
 * Stepper du frontend.
 *
 * @param status               statut local YowPainter (voir {@code ArtistRegistrationStatus})
 * @param step                 index d'étape (0..5) pour le Stepper
 * @param stepLabel            libellé humain de l'étape courante
 * @param governanceStatus     statut de gouvernance côté kernel (PENDING_REVIEW / APPROVED / ...) si connu
 * @param canSubmitBusinessActor l'artiste peut soumettre son profil BA
 * @param canCreateOrganization  l'artiste peut créer son organisation (BA approuvé)
 */
@Builder
public record ProvisioningStatusResponse(
        String status,
        int step,
        String stepLabel,
        String governanceStatus,
        UUID businessActorId,
        UUID organizationId,
        UUID tenantId,
        boolean canSubmitBusinessActor,
        boolean canCreateOrganization,
        String message
) {
}
