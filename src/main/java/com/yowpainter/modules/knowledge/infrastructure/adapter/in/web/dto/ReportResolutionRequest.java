package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReportResolutionRequest {
    @Size(max = 1000)
    private String note;
}
