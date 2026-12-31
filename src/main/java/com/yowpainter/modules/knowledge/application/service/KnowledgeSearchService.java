package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Point d'entree de la recherche globale pour les contenus d'apprentissage.
 * Seuls les contenus publies sont retournes.
 */
@Service
@RequiredArgsConstructor
public class KnowledgeSearchService {

    private final KnowledgeSheetService sheetService;
    private final KnowledgeRoadmapService roadmapService;

    public List<SheetResponse> searchSheets(String query, int limit) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return sheetService.searchPublished(query.trim(), null, null, null, null, "recent", 0, limit).getContent();
    }

    public List<RoadmapResponse> searchRoadmaps(String query, int limit) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return roadmapService.searchPublished(query.trim(), null, null, null, "recent", 0, limit).getContent();
    }
}
