package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmapStep;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SheetRoadmapsEnricherTest {

    @Mock private KnowledgeRoadmapRepositoryPort roadmapRepository;
    @InjectMocks private SheetRoadmapsEnricher enricher;

    @Test
    void roadmapReferenceTellsWhichStepCitesTheSheet() {
        KnowledgeSheet sheet = KnowledgeSheet.builder().id(UUID.randomUUID()).build();
        KnowledgeSheet other = KnowledgeSheet.builder().id(UUID.randomUUID()).build();
        KnowledgeRoadmap roadmap = KnowledgeRoadmap.builder().id(UUID.randomUUID()).slug("initiation-huile")
                .title("Initiation a l'huile").build();
        roadmap.replaceSteps(new ArrayList<>(List.of(
                KnowledgeRoadmapStep.builder().title("Preparer").sheets(new ArrayList<>(List.of(other))).build(),
                KnowledgeRoadmapStep.builder().title("Peindre").sheets(new ArrayList<>(List.of(other, sheet))).build())));
        when(roadmapRepository.findPublishedContainingSheet(sheet.getId())).thenReturn(List.of(roadmap));
        SheetResponse response = SheetResponse.builder().build();

        enricher.enrich(sheet, response, true);

        assertThat(response.getRoadmaps()).hasSize(1);
        SheetResponse.RoadmapRef ref = response.getRoadmaps().get(0);
        assertThat(ref.getSlug()).isEqualTo("initiation-huile");
        assertThat(ref.getStepPosition()).isEqualTo(1);
        assertThat(ref.getStepTitle()).isEqualTo("Peindre");
    }

    @Test
    void unsavedSheetIsLeftUntouched() {
        SheetResponse response = SheetResponse.builder().build();

        enricher.enrich(KnowledgeSheet.builder().build(), response, true);

        assertThat(response.getRoadmaps()).isNull();
        verifyNoInteractions(roadmapRepository);
    }
}
