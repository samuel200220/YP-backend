package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoadmapStepRequest {

    @NotBlank(message = "Le titre de l'etape est obligatoire")
    @Size(max = 255)
    private String title;

    private String description;

    /** Fiches de l'etape, dans l'ordre de lecture conseille. */
    @Size(max = 20, message = "20 fiches maximum par etape")
    private List<UUID> sheetIds;
}
