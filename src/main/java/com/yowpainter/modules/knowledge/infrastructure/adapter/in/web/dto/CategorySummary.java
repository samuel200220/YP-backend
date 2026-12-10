package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class CategorySummary {
    private UUID id;
    private String name;
    private String slug;
}
