package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeTag;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeTagRepositoryPort {
    KnowledgeTag save(KnowledgeTag tag);
    Optional<KnowledgeTag> findById(UUID id);
    Optional<KnowledgeTag> findBySlug(String slug);
    List<KnowledgeTag> findAllOrdered();
    boolean existsBySlug(String slug);
    void delete(KnowledgeTag tag);
}
