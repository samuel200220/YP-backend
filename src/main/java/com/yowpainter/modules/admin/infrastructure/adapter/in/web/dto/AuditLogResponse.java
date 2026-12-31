package com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class AuditLogResponse {
    private UUID id;
    private UUID actorId;
    private String actorEmail;
    private String action;
    private String targetType;
    private UUID targetId;
    private String details;
    private LocalDateTime createdAt;
}
