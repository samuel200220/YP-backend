package com.yowpainter.shared.kernel.adapter.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/** Réponse de gouvernance organisation (kernel {@code OrganizationResponse}, champs utiles). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KernelGovernedOrganizationDto(
        UUID id,
        UUID businessActorId,
        String code,
        String shortName,
        String longName,
        String status
) {
}
