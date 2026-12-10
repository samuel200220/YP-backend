package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

/** Peintre positionne sur la carte interactive. */
@Data
@Builder
public class PainterMapPoint {
    private UUID id;
    private String slug;
    private String name;
    private String avatarUrl;
    private String location;
    private List<String> specialties;
    private double latitude;
    private double longitude;
    private long publishedSheets;
}
