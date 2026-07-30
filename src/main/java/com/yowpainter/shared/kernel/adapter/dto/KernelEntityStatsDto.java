package com.yowpainter.shared.kernel.adapter.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.UUID;

/**
 * Statistiques d'engagement d'une entité côté kernel ({@code EntityStats}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KernelEntityStatsDto(
        UUID entityId,
        String entityType,
        Integer totalLikes,
        Integer totalDislikes,
        List<UUID> likedUsers,
        List<UUID> dislikedUsers,
        UUID tenantId
) {}
