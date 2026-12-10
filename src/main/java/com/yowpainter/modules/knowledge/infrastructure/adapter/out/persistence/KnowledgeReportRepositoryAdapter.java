package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeReport;
import com.yowpainter.modules.knowledge.domain.model.ReportStatus;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeReportRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KnowledgeReportRepositoryAdapter implements KnowledgeReportRepositoryPort {

    private final KnowledgeReportJpaRepository jpaRepository;

    @Override
    public KnowledgeReport save(KnowledgeReport report) {
        return jpaRepository.save(report);
    }

    @Override
    public Optional<KnowledgeReport> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Page<KnowledgeReport> search(ReportStatus status, Pageable pageable) {
        return jpaRepository.search(status, pageable);
    }
}
