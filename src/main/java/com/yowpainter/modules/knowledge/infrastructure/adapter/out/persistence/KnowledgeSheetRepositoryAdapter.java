package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.SheetSearchCriteria;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KnowledgeSheetRepositoryAdapter implements KnowledgeSheetRepositoryPort {

    private final KnowledgeSheetJpaRepository jpaRepository;

    @Override
    public KnowledgeSheet save(KnowledgeSheet sheet) {
        return jpaRepository.save(sheet);
    }

    @Override
    public Optional<KnowledgeSheet> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<KnowledgeSheet> findBySlug(String slug) {
        return jpaRepository.findBySlug(slug);
    }

    @Override
    public List<KnowledgeSheet> findAllById(Collection<UUID> ids) {
        return jpaRepository.findAllById(ids);
    }

    @Override
    public boolean existsBySlug(String slug) {
        return jpaRepository.existsBySlug(slug);
    }

    @Override
    public Page<KnowledgeSheet> search(SheetSearchCriteria criteria, Pageable pageable) {
        return jpaRepository.findAll(KnowledgeSheetSpecifications.fromCriteria(criteria), pageable);
    }

    @Override
    public List<KnowledgeSheet> findByAuthorId(UUID authorId) {
        return jpaRepository.findByAuthorIdOrderByUpdatedAtDesc(authorId);
    }

    @Override
    public List<KnowledgeSheet> findByStatus(ContentStatus status) {
        return jpaRepository.findByStatusOrderBySubmittedAtAsc(status);
    }

    @Override
    public List<KnowledgeSheet> findReferencing(UUID sheetId) {
        return jpaRepository.findReferencing(sheetId);
    }

    @Override
    public List<KnowledgeSheet> findPublishedInCategory(UUID categoryId, UUID excludedId, int limit) {
        return jpaRepository.findPublishedInCategory(categoryId, excludedId, PageRequest.of(0, Math.max(1, limit)));
    }

    @Override
    public long countByCategoryId(UUID categoryId) {
        return jpaRepository.countByCategory_Id(categoryId);
    }

    @Override
    public Map<UUID, Long> countPublishedByCategory() {
        Map<UUID, Long> counts = new HashMap<>();
        for (Object[] row : jpaRepository.countPublishedGroupedByCategory()) {
            counts.put((UUID) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    @Override
    public void incrementViewCount(UUID id) {
        jpaRepository.incrementViewCount(id);
    }

    @Override
    public void delete(KnowledgeSheet sheet) {
        jpaRepository.delete(sheet);
    }
}
