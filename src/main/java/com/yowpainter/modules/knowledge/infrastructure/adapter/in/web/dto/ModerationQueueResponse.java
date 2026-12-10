package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ModerationQueueResponse {
    private List<SheetResponse> sheets;
    private List<RoadmapResponse> roadmaps;
}
