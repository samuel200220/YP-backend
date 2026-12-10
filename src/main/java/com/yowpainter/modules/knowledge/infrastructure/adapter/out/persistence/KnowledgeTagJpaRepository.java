package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeTag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeTagJpaRepository extends JpaRepository<KnowledgeTag, UUID> {
    Optional<KnowledgeTag> findBySlug(String slug);
    List<KnowledgeTag> findAllByOrderByNameAsc();
    boolean existsBySlug(String slug);
}
