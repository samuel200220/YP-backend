package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import jakarta.validation.Valid;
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
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SheetRequest {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "La question est obligatoire")
    @Size(max = 500)
    private String question;

    private String summary;

    @Size(max = 120)
    private String tool;

    @Min(1)
    @Max(600)
    private Integer readingTimeMinutes;

    @NotNull(message = "Le niveau est obligatoire")
    private KnowledgeLevel level;

    @NotNull(message = "La categorie est obligatoire")
    private UUID categoryId;

    /** Libelles de tags ; les tags inexistants sont crees. */
    @Size(max = 20)
    private List<@Size(max = 80) String> tags;

    @Valid
    @Size(max = 30)
    private List<SectionRequest> sections;

    @Valid
    @Size(max = 10, message = "10 medias maximum par fiche")
    private List<MediaRequest> media;

    @Size(max = 1000)
    private String coverImageUrl;

    /** Devoir en rapport avec la fiche (obligatoire pour la publier). */
    @Valid
    private ExerciseRequest exercise;

    @Size(max = 40)
    private String pigmentCode;

    @Size(max = 8)
    private List<@Size(max = 20) String> swatch;

    @Size(max = 20)
    private List<UUID> relatedSheetIds;
}
