package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/** Statistiques d'un artiste sur ses fiches et roadmaps (tableau de bord "Analytiques"). */
@Data
@Builder
public class ArtistKnowledgeStatsResponse {
    private Map<ContentStatus, Long> sheetsByStatus;
    private Map<ContentStatus, Long> roadmapsByStatus;
    private long totalSheetViews;
    private long totalRoadmapViews;
    private long totalViews;
    private List<ContentViewStat> topSheets;
    private List<ContentViewStat> topRoadmaps;
    private long pendingQuestions;
    private long answeredQuestions;
    /** 10 pts / fiche publiee + 15 pts / roadmap publiee + 5 pts / question repondue + 1 pt / 100 vues. */
    private long contributorScore;
}
