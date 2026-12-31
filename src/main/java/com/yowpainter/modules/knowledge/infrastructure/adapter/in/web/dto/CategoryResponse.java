package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CategoryResponse {
    private UUID id;
    private UUID parentId;
    private String name;
    private String slug;
    private String description;
    private String icon;
    private String color;
    private int displayOrder;
    /** Nombre de fiches publiees directement dans cette categorie. */
    private long publishedSheetCount;
    /** Renseigne uniquement dans la vue arborescente. */
    private List<CategoryResponse> children;
}
