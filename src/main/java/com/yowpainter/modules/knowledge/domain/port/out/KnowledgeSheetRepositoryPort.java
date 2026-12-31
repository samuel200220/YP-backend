package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.SheetSearchCriteria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeSheetRepositoryPort {
    KnowledgeSheet save(KnowledgeSheet sheet);
    Optional<KnowledgeSheet> findById(UUID id);
    Optional<KnowledgeSheet> findBySlug(String slug);
    List<KnowledgeSheet> findAllById(Collection<UUID> ids);
    boolean existsBySlug(String slug);
    Page<KnowledgeSheet> search(SheetSearchCriteria criteria, Pageable pageable);
    List<KnowledgeSheet> findByAuthorId(UUID authorId);
    List<KnowledgeSheet> findByStatus(ContentStatus status);
    /** Fiches qui declarent {@code sheetId} comme fiche liee (sens inverse de la relation). */
    List<KnowledgeSheet> findReferencing(UUID sheetId);
    /** Fiches publiees de la meme categorie, hors fiche courante. */
    List<KnowledgeSheet> findPublishedInCategory(UUID categoryId, UUID excludedId, int limit);
    long countByCategoryId(UUID categoryId);
    Map<UUID, Long> countPublishedByCategory();
    void incrementViewCount(UUID id);
    void delete(KnowledgeSheet sheet);
}
