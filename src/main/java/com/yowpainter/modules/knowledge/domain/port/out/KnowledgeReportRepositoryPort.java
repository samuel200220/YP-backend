package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeReport;
import com.yowpainter.modules.knowledge.domain.model.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface KnowledgeReportRepositoryPort {
    KnowledgeReport save(KnowledgeReport report);
    Optional<KnowledgeReport> findById(UUID id);
    /** {@code status} null = tous ; du plus recent au plus ancien. */
    Page<KnowledgeReport> search(ReportStatus status, Pageable pageable);
}
