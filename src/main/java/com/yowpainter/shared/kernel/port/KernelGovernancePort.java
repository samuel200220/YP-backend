package com.yowpainter.shared.kernel.port;

import java.util.List;
import java.util.UUID;

/**
 * Port vers la gouvernance du kernel ({@code /api/administration/governance/*}).
 * <p>
 * Utilisé par l'admin YowPainter pour approuver / rejeter les <strong>Business Actors</strong>
 * puis les <strong>organisations</strong>. Le JWT de l'admin connecté est relayé automatiquement
 * via le {@code RequestContext} (aucun compte technique n'est utilisé).
 * </p>
 */
public interface KernelGovernancePort {

    String ACTION_APPROVE = "APPROVE";
    String ACTION_REJECT = "REJECT";

    /** GET /api/administration/governance/business-actors?status=... */
    List<GovernedBusinessActor> listBusinessActors(String status);

    /** POST /api/administration/governance/business-actors/{id} — corps {@code {action, reason}}. */
    GovernedBusinessActor governBusinessActor(UUID businessActorId, String action, String reason);

    /** GET /api/administration/governance/organizations?status=... */
    List<GovernedOrganization> listOrganizations(String status);

    /** POST /api/administration/governance/organizations/{id} — corps {@code {action, reason}}. */
    GovernedOrganization governOrganization(UUID organizationId, String action, String reason);

    record GovernedBusinessActor(
            UUID id,
            UUID actorId,
            String code,
            String name,
            String governanceStatus,
            String niu,
            String tradeRegistryNumber
    ) {
    }

    record GovernedOrganization(
            UUID id,
            UUID businessActorId,
            String code,
            String shortName,
            String longName,
            String status
    ) {
    }
}
