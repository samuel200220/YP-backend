package com.yowpainter.shared.kernel.adapter.dto;

/**
 * Corps de POST /api/actors/onboarding (kernel actor-core).
 * Champs alignés sur {@code OnboardBusinessActorCommand} du kernel : identité commerciale
 * (nom, NIU, registre de commerce) et coordonnées. Le profil est créé au statut
 * {@code PENDING_REVIEW} côté kernel.
 */
public record KernelBusinessActorOnboardingRequestDto(
        String code,
        String name,
        String businessId,
        String niu,
        String tradeRegistryNumber,
        String website,
        String contactPhone,
        String businessAddress,
        String businessProfile,
        String type,
        String role,
        boolean isIndividual,
        boolean isAvailable,
        boolean isVerified,
        boolean isActive
) {
}
