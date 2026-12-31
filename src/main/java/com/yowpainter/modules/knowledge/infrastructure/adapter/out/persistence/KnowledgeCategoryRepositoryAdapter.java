package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeCategoryRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KnowledgeCategoryRepositoryAdapter implements KnowledgeCategoryRepositoryPort {

    private final KnowledgeCategoryJpaRepository jpaRepository;

    @Override
    public KnowledgeCategory save(KnowledgeCategory category) {
        return jpaRepository.save(category);
    }

    @Override
    public Optional<KnowledgeCategory> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<KnowledgeCategory> findBySlug(String slug) {
        return jpaRepository.findBySlug(slug);
    }

    @Override
    public List<KnowledgeCategory> findAllOrdered() {
        return jpaRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    @Override
    public List<KnowledgeCategory> findByParentId(UUID parentId) {
        return jpaRepository.findByParent_Id(parentId);
    }

    @Override
    public boolean existsBySlug(String slug) {
        return jpaRepository.existsBySlug(slug);
    }

    @Override
    public void delete(KnowledgeCategory category) {
        jpaRepository.delete(category);
    }
}
