package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeReport;
import com.yowpainter.modules.knowledge.domain.model.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface KnowledgeReportJpaRepository extends JpaRepository<KnowledgeReport, UUID> {

    @Query("SELECT r FROM KnowledgeReport r WHERE (:status IS NULL OR r.status = :status) ORDER BY r.createdAt DESC")
    Page<KnowledgeReport> search(@Param("status") ReportStatus status, Pageable pageable);
}
