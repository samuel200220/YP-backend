package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeQuestionRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ArtistKnowledgeStatsResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ContentViewStat;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Statistiques d'un artiste sur ses fiches et roadmaps.
 * Seul le total de vues par contenu est conserve : il n'existe pas d'historique mensuel.
 */
@Service
@RequiredArgsConstructor
public class KnowledgeArtistStatsService {

    static final int TOP_LIMIT = 5;

    private static final int POINTS_PER_PUBLISHED_SHEET = 10;
    private static final int POINTS_PER_PUBLISHED_ROADMAP = 15;
    private static final int POINTS_PER_ANSWER = 5;
    private static final int VIEWS_PER_POINT = 100;

    private final KnowledgeSheetRepositoryPort sheetRepository;
    private final KnowledgeRoadmapRepositoryPort roadmapRepository;
    private final KnowledgeQuestionRepositoryPort questionRepository;

    @Transactional(readOnly = true)
    public ArtistKnowledgeStatsResponse getMyStats(Artist artist) {
        List<KnowledgeSheet> sheets = sheetRepository.findByAuthorId(artist.getId());
        List<KnowledgeRoadmap> roadmaps = roadmapRepository.findByAuthorId(artist.getId());

        Map<ContentStatus, Long> sheetsByStatus = zeroed();
        sheets.forEach(sheet -> sheetsByStatus.merge(sheet.getStatus(), 1L, Long::sum));
        Map<ContentStatus, Long> roadmapsByStatus = zeroed();
        roadmaps.forEach(roadmap -> roadmapsByStatus.merge(roadmap.getStatus(), 1L, Long::sum));

        long sheetViews = sheets.stream().mapToLong(KnowledgeSheet::getViewCount).sum();
        long roadmapViews = roadmaps.stream().mapToLong(KnowledgeRoadmap::getViewCount).sum();
        long answered = questionRepository.countAnsweredBy(artist.getId());
        long totalViews = sheetViews + roadmapViews;

        long score = sheetsByStatus.get(ContentStatus.PUBLISHED) * POINTS_PER_PUBLISHED_SHEET
                + roadmapsByStatus.get(ContentStatus.PUBLISHED) * POINTS_PER_PUBLISHED_ROADMAP
                + answered * POINTS_PER_ANSWER
                + totalViews / VIEWS_PER_POINT;

        return ArtistKnowledgeStatsResponse.builder()
                .sheetsByStatus(sheetsByStatus)
                .roadmapsByStatus(roadmapsByStatus)
                .totalSheetViews(sheetViews)
                .totalRoadmapViews(roadmapViews)
                .totalViews(totalViews)
                .topSheets(sheets.stream()
                        .filter(KnowledgeSheet::isPublished)
                        .sorted(Comparator.comparingLong(KnowledgeSheet::getViewCount).reversed())
                        .limit(TOP_LIMIT)
                        .map(sheet -> ContentViewStat.builder()
                                .id(sheet.getId())
                                .slug(sheet.getSlug())
                                .title(sheet.getTitle())
                                .viewCount(sheet.getViewCount())
                                .pigmentCode(sheet.getPigmentCode())
                                .swatch(KnowledgeSheetMapper.splitSwatch(sheet.getSwatchColors()))
                                .build())
                        .toList())
                .topRoadmaps(roadmaps.stream()
                        .filter(KnowledgeRoadmap::isPublished)
                        .sorted(Comparator.comparingLong(KnowledgeRoadmap::getViewCount).reversed())
                        .limit(TOP_LIMIT)
                        .map(roadmap -> ContentViewStat.builder()
                                .id(roadmap.getId())
                                .slug(roadmap.getSlug())
                                .title(roadmap.getTitle())
                                .viewCount(roadmap.getViewCount())
                                .build())
                        .toList())
                .pendingQuestions(questionRepository.countPending())
                .answeredQuestions(answered)
                .contributorScore(score)
                .build();
    }

    private static Map<ContentStatus, Long> zeroed() {
        Map<ContentStatus, Long> map = new EnumMap<>(ContentStatus.class);
        for (ContentStatus status : ContentStatus.values()) {
            map.put(status, 0L);
        }
        return map;
    }
}
