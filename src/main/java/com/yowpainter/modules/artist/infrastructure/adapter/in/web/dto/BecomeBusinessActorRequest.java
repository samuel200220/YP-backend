package com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Formulaire « Devenir Business Actor » : identité commerciale de l'artiste.
 * Relayé au kernel via POST /api/actors/onboarding.
 */
public record BecomeBusinessActorRequest(
        @NotBlank(message = "Le nom commercial est requis") String name,
        String businessId,
        String niu,
        String tradeRegistryNumber,
        String website,
        String contactPhone,
        String businessAddress,
        String businessProfile
) {
}
