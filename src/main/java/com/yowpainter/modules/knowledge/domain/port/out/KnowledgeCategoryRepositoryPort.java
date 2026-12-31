package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeCategoryRepositoryPort {
    KnowledgeCategory save(KnowledgeCategory category);
    Optional<KnowledgeCategory> findById(UUID id);
    Optional<KnowledgeCategory> findBySlug(String slug);
    List<KnowledgeCategory> findAllOrdered();
    List<KnowledgeCategory> findByParentId(UUID parentId);
    boolean existsBySlug(String slug);
    void delete(KnowledgeCategory category);
}
