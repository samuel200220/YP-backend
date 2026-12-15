package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
public class RoadmapRequest {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 255)
    private String title;

    private String summary;

    @Size(max = 120)
    private String audience;

    @Size(max = 60)
    private String durationLabel;

    @NotNull(message = "Le niveau est obligatoire")
    private KnowledgeLevel level;

    /** Categorie principale (optionnelle). */
    private UUID categoryId;

    @Size(max = 1000)
    private String coverImageUrl;

    /** Exercice final du parcours (facultatif : un exercice est compose a partir des etapes sinon). */
    @Valid
    private ExerciseRequest exercise;

    @Valid
    @NotEmpty(message = "Ajoutez au moins une etape")
    @Size(max = 50, message = "50 etapes maximum")
    private List<RoadmapStepRequest> steps;
}
