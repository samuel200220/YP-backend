package com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Corps de POST /api/artworks/{id}/rate — note 0..5 + retour optionnel. */
public record ArtworkRateRequest(
        @NotNull @Min(0) @Max(5) Integer score,
        String feedback
) {}
