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
 * Fiche de connaissance. Les champs de detail (sections, medias, fiches liees...)
 * ne sont renseignes que dans la vue detail.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SheetResponse {
    private UUID id;
    private String slug;
    private String title;
    private String question;
    private String summary;
    private String tool;
    private Integer readingTimeMinutes;
    private KnowledgeLevel level;
    private CategorySummary category;
    private List<TagResponse> tags;
    private AuthorSummary author;
    private ContentStatus status;
    private long viewCount;
    private String coverImageUrl;
    private String pigmentCode;
    private List<String> swatch;
    private LocalDateTime publishedAt;
    private LocalDateTime updatedAt;

    // --- detail
    private com.yowpainter.modules.knowledge.domain.model.Exercise exercise;
    private List<SectionResponse> sections;
    private List<MediaResponse> media;
    private List<SheetResponse> relatedSheets;
    private List<RoadmapRef> roadmaps;
    private String rejectionReason;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;

    /** Reference legere vers une roadmap qui inclut cette fiche. */
    @Data
    @Builder
    public static class RoadmapRef {
        private UUID id;
        private String slug;
        private String title;
        /** Position (a partir de 0) de la premiere etape qui cite la fiche. */
        private int stepPosition;
        private String stepTitle;
    }
}
