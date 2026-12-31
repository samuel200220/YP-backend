package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.RoadmapSearchCriteria;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KnowledgeRoadmapRepositoryAdapter implements KnowledgeRoadmapRepositoryPort {

    private final KnowledgeRoadmapJpaRepository jpaRepository;

    @Override
    public KnowledgeRoadmap save(KnowledgeRoadmap roadmap) {
        return jpaRepository.save(roadmap);
    }

    @Override
    public Optional<KnowledgeRoadmap> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<KnowledgeRoadmap> findBySlug(String slug) {
        return jpaRepository.findBySlug(slug);
    }

    @Override
    public boolean existsBySlug(String slug) {
        return jpaRepository.existsBySlug(slug);
    }

    @Override
    public Page<KnowledgeRoadmap> search(RoadmapSearchCriteria criteria, Pageable pageable) {
        return jpaRepository.findAll(KnowledgeRoadmapSpecifications.fromCriteria(criteria), pageable);
    }

    @Override
    public List<KnowledgeRoadmap> findByAuthorId(UUID authorId) {
        return jpaRepository.findByAuthorIdOrderByUpdatedAtDesc(authorId);
    }

    @Override
    public List<KnowledgeRoadmap> findByStatus(ContentStatus status) {
        return jpaRepository.findByStatusOrderBySubmittedAtAsc(status);
    }

    @Override
    public List<KnowledgeRoadmap> findPublishedContainingSheet(UUID sheetId) {
        return jpaRepository.findPublishedContainingSheet(sheetId);
    }

    @Override
    public void incrementViewCount(UUID id) {
        jpaRepository.incrementViewCount(id);
    }

    @Override
    public void delete(KnowledgeRoadmap roadmap) {
        jpaRepository.delete(roadmap);
    }
}
