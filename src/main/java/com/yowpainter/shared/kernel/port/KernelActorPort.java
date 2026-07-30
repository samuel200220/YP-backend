package com.yowpainter.shared.kernel.port;

import java.util.Optional;
import java.util.UUID;

/**
 * Port vers le module <em>actor-core</em> du kernel ({@code /api/actors}).
 * Sert au parcours « Devenir Business Actor » : l'artiste soumet son profil BA,
 * qui reste au statut {@code PENDING_REVIEW} jusqu'à validation admin (gouvernance).
 */
public interface KernelActorPort {

    /** POST /api/actors/onboarding — soumet le profil Business Actor (token de l'utilisateur relayé). */
    BusinessActorView submitOnboarding(OnboardingCommand command, String accessToken);

    /** GET /api/actors/me — profil Business Actor de l'utilisateur courant (statut de gouvernance inclus). */
    Optional<BusinessActorView> getMyBusinessActor(String accessToken);

    record OnboardingCommand(
            String code,
            String name,
            String businessId,
            String niu,
            String tradeRegistryNumber,
            String website,
            String contactPhone,
            String businessAddress,
            String businessProfile
    ) {
    }

    record BusinessActorView(
            UUID id,
            UUID actorId,
            String code,
            String name,
            String governanceStatus
    ) {
    }
}
