package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeQuestionRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ArtistKnowledgeStatsResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeArtistStatsServiceTest {

    @Mock private KnowledgeSheetRepositoryPort sheetRepository;
    @Mock private KnowledgeRoadmapRepositoryPort roadmapRepository;
    @Mock private KnowledgeQuestionRepositoryPort questionRepository;

    @Test
    void statsAggregateStatusesViewsTopContentAndScore() {
        KnowledgeStatsFixture f = new KnowledgeStatsFixture();
        List<KnowledgeSheet> sheets = new ArrayList<>(List.of(
                f.sheet("a", ContentStatus.PUBLISHED, 892),
                f.sheet("b", ContentStatus.PUBLISHED, 728),
                f.sheet("c", ContentStatus.DRAFT, 5),
                f.sheet("d", ContentStatus.REVIEW, 0)));
        for (int i = 0; i < 6; i++) {
            sheets.add(f.sheet("extra" + i, ContentStatus.PUBLISHED, 10 + i));
        }
        List<KnowledgeRoadmap> roadmaps = List.of(
                f.roadmap("r1", ContentStatus.PUBLISHED, 300),
                f.roadmap("r2", ContentStatus.REJECTED, 2));
        when(sheetRepository.findByAuthorId(f.artist.getId())).thenReturn(sheets);
        when(roadmapRepository.findByAuthorId(f.artist.getId())).thenReturn(roadmaps);
        when(questionRepository.countAnsweredBy(f.artist.getId())).thenReturn(4L);
        when(questionRepository.countPending()).thenReturn(7L);

        ArtistKnowledgeStatsResponse stats = new KnowledgeArtistStatsService(
                sheetRepository, roadmapRepository, questionRepository).getMyStats(f.artist);

        assertThat(stats.getSheetsByStatus()).containsEntry(ContentStatus.PUBLISHED, 8L)
                .containsEntry(ContentStatus.DRAFT, 1L).containsEntry(ContentStatus.REVIEW, 1L)
                .containsEntry(ContentStatus.ARCHIVED, 0L);
        assertThat(stats.getRoadmapsByStatus()).containsEntry(ContentStatus.PUBLISHED, 1L)
                .containsEntry(ContentStatus.REJECTED, 1L);
        // 892 + 728 + 5 + 0 + (10+11+12+13+14+15)
        assertThat(stats.getTotalSheetViews()).isEqualTo(1700L);
        assertThat(stats.getTotalRoadmapViews()).isEqualTo(302L);
        assertThat(stats.getTotalViews()).isEqualTo(2002L);
        assertThat(stats.getTopSheets()).extracting("slug").containsExactly("a", "b", "extra5", "extra4", "extra3");
        assertThat(stats.getTopRoadmaps()).extracting("slug").containsExactly("r1");
        assertThat(stats.getPendingQuestions()).isEqualTo(7L);
        assertThat(stats.getAnsweredQuestions()).isEqualTo(4L);
        // 8 fiches * 10 + 1 roadmap * 15 + 4 reponses * 5 + 2002 / 100
        assertThat(stats.getContributorScore()).isEqualTo(80 + 15 + 20 + 20);
    }

    @Test
    void artistWithoutContentGetsZeroedStats() {
        KnowledgeStatsFixture f = new KnowledgeStatsFixture();
        when(sheetRepository.findByAuthorId(f.artist.getId())).thenReturn(List.of());
        when(roadmapRepository.findByAuthorId(f.artist.getId())).thenReturn(List.of());

        ArtistKnowledgeStatsResponse stats = new KnowledgeArtistStatsService(
                sheetRepository, roadmapRepository, questionRepository).getMyStats(f.artist);

        assertThat(stats.getTotalViews()).isZero();
        assertThat(stats.getContributorScore()).isZero();
        assertThat(stats.getTopSheets()).isEmpty();
        assertThat(stats.getSheetsByStatus().values()).containsOnly(0L);
    }

    private static final class KnowledgeStatsFixture {
        final Artist artist = new Artist();

        KnowledgeStatsFixture() {
            artist.setId(UUID.randomUUID());
        }

        KnowledgeSheet sheet(String slug, ContentStatus status, long views) {
            return KnowledgeSheet.builder().id(UUID.randomUUID()).slug(slug).title(slug)
                    .authorId(artist.getId()).status(status).viewCount(views).build();
        }

        KnowledgeRoadmap roadmap(String slug, ContentStatus status, long views) {
            return KnowledgeRoadmap.builder().id(UUID.randomUUID()).slug(slug).title(slug)
                    .authorId(artist.getId()).status(status).viewCount(views).build();
        }
    }
}
