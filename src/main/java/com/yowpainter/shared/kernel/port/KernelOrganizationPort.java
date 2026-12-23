package com.yowpainter.shared.kernel.port;

import java.util.UUID;

/**
 * Port vers le module <em>organization-core</em> du kernel ({@code /api/organizations}).
 * <p>
 * Dans le nouveau pipeline, l'organisation est créée par l'artiste lui-même (auto-service),
 * dans son espace actif. Son approbation ne passe plus par cet endpoint mais par la
 * gouvernance ({@link KernelGovernancePort}).
 * </p>
 */
public interface KernelOrganizationPort {

    /** POST /api/organizations — crée l'organisation (token de l'artiste relayé). */
    OrganizationView createOrganization(CreateOrganizationCommand command, String accessToken);

    record CreateOrganizationCommand(
            UUID businessActorId,
            String code,
            String shortName,
            String longName,
            String email
    ) {
    }

    record OrganizationView(UUID id, UUID businessActorId, String code, String shortName, String longName) {
    }
}
