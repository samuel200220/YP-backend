package com.yowpainter.modules.admin.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.admin.domain.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface AuditLogJpaRepository extends JpaRepository<AuditLog, UUID> {

    @Query("SELECT a FROM AuditLog a WHERE (:action IS NULL OR a.action = :action) "
            + "AND (:targetType IS NULL OR a.targetType = :targetType) ORDER BY a.createdAt DESC")
    Page<AuditLog> search(@Param("action") String action, @Param("targetType") String targetType, Pageable pageable);
}
