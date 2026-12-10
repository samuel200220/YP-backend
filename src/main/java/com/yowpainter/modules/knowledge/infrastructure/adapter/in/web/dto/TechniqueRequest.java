package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class TechniqueRequest {

    @NotBlank(message = "Le nom de la technique est obligatoire")
    @Size(max = 120)
    private String name;

    @Size(max = 140)
    private String slug;

    private String description;

    @Size(max = 40)
    private String icon;

    @NotNull(message = "Le niveau est obligatoire")
    private KnowledgeLevel level;

    /** Fiche de reference (doit etre publiee). */
    private UUID sheetId;

    private Integer displayOrder;
}
