package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRequest {

    @NotBlank(message = "Le nom de la categorie est obligatoire")
    @Size(max = 120)
    private String name;

    /** Optionnel : genere depuis le nom si absent. */
    @Size(max = 140)
    private String slug;

    private String description;

    @Size(max = 40)
    private String icon;

    @Size(max = 20)
    private String color;

    /** Categorie parente (null = racine). */
    private UUID parentId;

    private Integer displayOrder;
}
