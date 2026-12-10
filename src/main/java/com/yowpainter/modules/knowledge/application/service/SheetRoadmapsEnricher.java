package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmapStep;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Ajoute au detail d'une fiche la liste des roadmaps publiees qui la citent.
 */
@Component
@RequiredArgsConstructor
public class SheetRoadmapsEnricher implements KnowledgeSheetDetailEnricher {

    private final KnowledgeRoadmapRepositoryPort roadmapRepository;

    @Override
    public void enrich(KnowledgeSheet sheet, SheetResponse response, boolean publicView) {
        if (sheet.getId() == null) {
            return;
        }
        response.setRoadmaps(roadmapRepository.findPublishedContainingSheet(sheet.getId()).stream()
                .map(roadmap -> toRef(roadmap, sheet))
                .toList());
    }

    private static SheetResponse.RoadmapRef toRef(KnowledgeRoadmap roadmap, KnowledgeSheet sheet) {
        KnowledgeRoadmapStep step = roadmap.getSteps().stream()
                .filter(candidate -> candidate.getSheets().stream().anyMatch(s -> sheet.getId().equals(s.getId())))
                .findFirst()
                .orElse(null);
        return SheetResponse.RoadmapRef.builder()
                .id(roadmap.getId())
                .slug(roadmap.getSlug())
                .title(roadmap.getTitle())
                .stepPosition(step != null ? step.getPosition() : 0)
                .stepTitle(step != null ? step.getTitle() : null)
                .build();
    }
}
