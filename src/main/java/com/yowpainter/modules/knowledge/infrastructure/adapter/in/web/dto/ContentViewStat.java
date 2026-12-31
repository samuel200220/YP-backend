package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class ContentViewStat {
    private UUID id;
    private String slug;
    private String title;
    private long viewCount;
    private String pigmentCode;
    private List<String> swatch;
}
