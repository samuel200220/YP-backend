package com.yowpainter.modules.admin.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.admin.domain.model.AuditLog;
import com.yowpainter.modules.admin.domain.port.out.AuditLogRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuditLogRepositoryAdapter implements AuditLogRepositoryPort {

    private final AuditLogJpaRepository jpaRepository;

    @Override
    public AuditLog save(AuditLog entry) {
        return jpaRepository.save(entry);
    }

    @Override
    public Page<AuditLog> search(String action, String targetType, Pageable pageable) {
        return jpaRepository.search(action, targetType, pageable);
    }
}
