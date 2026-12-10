package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class TechniqueResponse {
    private UUID id;
    private String name;
    private String slug;
    private String description;
    private String icon;
    private KnowledgeLevel level;
    private int displayOrder;
    /** Fiche de reference ; null si "fiche a venir". */
    private UUID sheetId;
    private String sheetSlug;
    private String sheetTitle;
}
