package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class QuestionRequest {
    @NotBlank
    @Size(max = 500)
    private String text;

    /** Nom facultatif ; "Visiteur anonyme" par defaut. */
    @Size(max = 100)
    private String authorName;
}
