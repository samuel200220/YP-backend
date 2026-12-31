package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeTechnique;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeTechniqueJpaRepository extends JpaRepository<KnowledgeTechnique, UUID> {
    Optional<KnowledgeTechnique> findBySlug(String slug);
    List<KnowledgeTechnique> findAllByOrderByDisplayOrderAscNameAsc();
    boolean existsBySlug(String slug);
}
