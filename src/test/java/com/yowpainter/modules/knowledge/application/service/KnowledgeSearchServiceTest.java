package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeSearchServiceTest {

    @Mock private KnowledgeSheetService sheetService;
    @Mock private KnowledgeRoadmapService roadmapService;
    @InjectMocks private KnowledgeSearchService service;

    @Test
    void searchesOnlyPublishedContentMostRecentFirstWithTheRequestedLimit() {
        SheetResponse sheet = SheetResponse.builder().slug("glacis").build();
        RoadmapResponse roadmap = RoadmapResponse.builder().slug("initiation").build();
        when(sheetService.searchPublished("glacis", null, null, null, null, "recent", 0, 10))
                .thenReturn(PageResponse.<SheetResponse>builder().content(List.of(sheet)).build());
        when(roadmapService.searchPublished("glacis", null, null, null, "recent", 0, 10))
                .thenReturn(PageResponse.<RoadmapResponse>builder().content(List.of(roadmap)).build());

        assertThat(service.searchSheets("  glacis ", 10)).containsExactly(sheet);
        assertThat(service.searchRoadmaps("glacis", 10)).containsExactly(roadmap);
    }

    @Test
    void blankQueriesReturnNothingWithoutHittingTheDatabase() {
        assertThat(service.searchSheets("  ", 10)).isEmpty();
        assertThat(service.searchRoadmaps(null, 10)).isEmpty();
        verifyNoInteractions(sheetService, roadmapService);
    }
}
