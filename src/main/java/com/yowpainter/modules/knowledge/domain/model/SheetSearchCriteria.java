package com.yowpainter.modules.knowledge.domain.model;

import lombok.Builder;

import java.util.Collection;
import java.util.UUID;

/**
 * Criteres de recherche des fiches. Les champs null sont ignores.
 */
@Builder
public record SheetSearchCriteria(
        String query,
        Collection<ContentStatus> statuses,
        Collection<UUID> categoryIds,
        KnowledgeLevel level,
        String tagSlug,
        UUID authorId
) {
}
