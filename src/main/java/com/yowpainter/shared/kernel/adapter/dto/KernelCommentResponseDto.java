package com.yowpainter.shared.kernel.adapter.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

/**
 * Réponse d'un commentaire du kernel (GET /api/v1/ratings/comments/by-entityId).
 * Miroir de {@code Comment} (module vertical-apps).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KernelCommentResponseDto(
        UUID id,
        String content,
        UUID commentByUser,
        String commentByName,
        Instant createdAt,
        Instant updatedAt,
        UUID entityId,
        String entityType,
        UUID tenantId
) {}
