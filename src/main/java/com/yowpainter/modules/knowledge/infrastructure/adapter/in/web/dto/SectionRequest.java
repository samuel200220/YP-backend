package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SectionRequest {

    /** Libelle court (ex: "Definition", "Tutoriel"). */
    @Size(max = 80)
    private String label;

    @NotBlank(message = "Le titre de section est obligatoire")
    @Size(max = 255)
    private String title;

    private List<String> paragraphs;
}
