package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.Exercise;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Devoir redige par le peintre pour sa fiche, ou pour l'exercice final d'une roadmap. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExerciseRequest {

    @NotNull(message = "Le type de devoir est obligatoire")
    private Exercise.Kind kind;

    @NotBlank(message = "Le titre du devoir est obligatoire")
    @Size(max = 80, message = "Le titre du devoir ne doit pas depasser 80 caracteres")
    private String title;

    /** Une etape par ligne, 1 a 4 etapes. */
    @NotBlank(message = "Les etapes du devoir sont obligatoires")
    @Size(max = 600)
    private String instructions;

    /** Noms des pigments du melangeur a utiliser (obligatoire pour un melange). */
    private List<@Size(max = 40) String> colors;

    @Min(0)
    @Max(10)
    private int minItems;
}
