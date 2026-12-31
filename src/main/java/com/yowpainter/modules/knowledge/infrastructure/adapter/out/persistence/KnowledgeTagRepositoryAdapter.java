package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeTag;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeTagRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KnowledgeTagRepositoryAdapter implements KnowledgeTagRepositoryPort {

    private final KnowledgeTagJpaRepository jpaRepository;

    @Override
    public KnowledgeTag save(KnowledgeTag tag) {
        return jpaRepository.save(tag);
    }

    @Override
    public Optional<KnowledgeTag> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<KnowledgeTag> findBySlug(String slug) {
        return jpaRepository.findBySlug(slug);
    }

    @Override
    public List<KnowledgeTag> findAllOrdered() {
        return jpaRepository.findAllByOrderByNameAsc();
    }

    @Override
    public boolean existsBySlug(String slug) {
        return jpaRepository.existsBySlug(slug);
    }

    @Override
    public void delete(KnowledgeTag tag) {
        jpaRepository.delete(tag);
    }
}
