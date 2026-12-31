package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.RoadmapSearchCriteria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeRoadmapRepositoryPort {
    KnowledgeRoadmap save(KnowledgeRoadmap roadmap);
    Optional<KnowledgeRoadmap> findById(UUID id);
    Optional<KnowledgeRoadmap> findBySlug(String slug);
    boolean existsBySlug(String slug);
    Page<KnowledgeRoadmap> search(RoadmapSearchCriteria criteria, Pageable pageable);
    List<KnowledgeRoadmap> findByAuthorId(UUID authorId);
    List<KnowledgeRoadmap> findByStatus(ContentStatus status);
    /** Roadmaps publiees dont une etape renvoie a la fiche donnee. */
    List<KnowledgeRoadmap> findPublishedContainingSheet(UUID sheetId);
    void incrementViewCount(UUID id);
    void delete(KnowledgeRoadmap roadmap);
}
