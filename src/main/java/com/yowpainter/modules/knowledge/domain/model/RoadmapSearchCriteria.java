package com.yowpainter.modules.knowledge.domain.model;

import lombok.Builder;

import java.util.Collection;
import java.util.UUID;

@Builder
public record RoadmapSearchCriteria(
        String query,
        Collection<ContentStatus> statuses,
        Collection<UUID> categoryIds,
        KnowledgeLevel level,
        UUID authorId
) {
}
