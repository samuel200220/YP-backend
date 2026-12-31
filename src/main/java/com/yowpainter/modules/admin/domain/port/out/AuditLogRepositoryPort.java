package com.yowpainter.modules.admin.domain.port.out;

import com.yowpainter.modules.admin.domain.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogRepositoryPort {
    AuditLog save(AuditLog entry);
    /** Filtres optionnels (null = ignore), tri du plus recent au plus ancien. */
    Page<AuditLog> search(String action, String targetType, Pageable pageable);
}
