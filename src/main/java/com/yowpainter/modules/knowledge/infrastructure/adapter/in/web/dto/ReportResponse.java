package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.ReportStatus;
import com.yowpainter.modules.knowledge.domain.model.ReportTargetType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class ReportResponse {
    private UUID id;
    private ReportTargetType targetType;
    private UUID targetId;
    private String targetLabel;
    private String reason;
    private String reporterName;
    private ReportStatus status;
    private String resolutionNote;
    private UUID handledBy;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;
}
