package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeTechnique;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeTechniqueRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KnowledgeTechniqueRepositoryAdapter implements KnowledgeTechniqueRepositoryPort {

    private final KnowledgeTechniqueJpaRepository jpaRepository;

    @Override
    public KnowledgeTechnique save(KnowledgeTechnique technique) {
        return jpaRepository.save(technique);
    }

    @Override
    public Optional<KnowledgeTechnique> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<KnowledgeTechnique> findBySlug(String slug) {
        return jpaRepository.findBySlug(slug);
    }

    @Override
    public List<KnowledgeTechnique> findAllOrdered() {
        return jpaRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    @Override
    public boolean existsBySlug(String slug) {
        return jpaRepository.existsBySlug(slug);
    }

    @Override
    public void delete(KnowledgeTechnique technique) {
        jpaRepository.delete(technique);
    }
}
