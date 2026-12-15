package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Roadmap. Les etapes et champs de suivi ne sont renseignes que dans la vue detail.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RoadmapResponse {
    private UUID id;
    private String slug;
    private String title;
    private String summary;
    private String audience;
    private String durationLabel;
    private KnowledgeLevel level;
    private CategorySummary category;
    private AuthorSummary author;
    private ContentStatus status;
    private long viewCount;
    private String coverImageUrl;
    private int stepCount;
    private int sheetCount;
    private LocalDateTime publishedAt;
    private LocalDateTime updatedAt;

    // --- detail
    private com.yowpainter.modules.knowledge.domain.model.Exercise exercise;
    private List<RoadmapStepResponse> steps;
    private String rejectionReason;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
}
