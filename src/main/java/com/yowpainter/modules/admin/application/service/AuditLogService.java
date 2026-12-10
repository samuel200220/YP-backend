package com.yowpainter.modules.admin.application.service;

import com.yowpainter.modules.admin.domain.model.AuditLog;
import com.yowpainter.modules.admin.domain.port.out.AuditLogRepositoryPort;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.AuditLogResponse;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Journal d'audit des actions d'administration et de moderation.
 * L'ecriture ne doit jamais faire echouer l'action auditee.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepositoryPort repository;

    public void record(AppUser actor, String action, String targetType, UUID targetId, String details) {
        try {
            repository.save(AuditLog.builder()
                    .actorId(actor != null ? actor.getId() : null)
                    .actorEmail(actor != null ? actor.getEmail() : null)
                    .action(action)
                    .targetType(targetType)
                    .targetId(targetId)
                    .details(details)
                    .build());
        } catch (Exception ex) {
            log.warn("Echec d'ecriture du journal d'audit ({} {} {}): {}", action, targetType, targetId, ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(String action, String targetType, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE));
        return PageResponse.of(
                repository.search(blankToNull(action), blankToNull(targetType), pageable),
                entry -> AuditLogResponse.builder()
                        .id(entry.getId())
                        .actorId(entry.getActorId())
                        .actorEmail(entry.getActorEmail())
                        .action(entry.getAction())
                        .targetType(entry.getTargetType())
                        .targetId(entry.getTargetId())
                        .details(entry.getDetails())
                        .createdAt(entry.getCreatedAt())
                        .build());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
