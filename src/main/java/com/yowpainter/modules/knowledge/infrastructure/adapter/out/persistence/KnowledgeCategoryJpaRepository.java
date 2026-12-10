package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeCategoryJpaRepository extends JpaRepository<KnowledgeCategory, UUID> {
    Optional<KnowledgeCategory> findBySlug(String slug);
    List<KnowledgeCategory> findAllByOrderByDisplayOrderAscNameAsc();
    List<KnowledgeCategory> findByParent_Id(UUID parentId);
    boolean existsBySlug(String slug);
}
