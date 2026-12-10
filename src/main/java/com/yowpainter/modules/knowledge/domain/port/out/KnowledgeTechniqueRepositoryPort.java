package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeTechnique;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeTechniqueRepositoryPort {
    KnowledgeTechnique save(KnowledgeTechnique technique);
    Optional<KnowledgeTechnique> findById(UUID id);
    Optional<KnowledgeTechnique> findBySlug(String slug);
    List<KnowledgeTechnique> findAllOrdered();
    boolean existsBySlug(String slug);
    void delete(KnowledgeTechnique technique);
}
