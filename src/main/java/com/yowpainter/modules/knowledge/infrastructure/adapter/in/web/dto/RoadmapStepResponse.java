package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RoadmapStepResponse {
    private int position;
    private String title;
    private String description;
    private List<SheetResponse> sheets;
}
