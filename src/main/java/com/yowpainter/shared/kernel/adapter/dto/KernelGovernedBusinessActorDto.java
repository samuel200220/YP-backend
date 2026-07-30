package com.yowpainter.shared.kernel.adapter.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/** Réponse de gouvernance Business Actor (kernel {@code BusinessActorResponse}, champs utiles). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KernelGovernedBusinessActorDto(
        UUID id,
        UUID actorId,
        String code,
        String name,
        String governanceStatus,
        String niu,
        String tradeRegistryNumber
) {
}
