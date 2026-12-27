package com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AppCommentRequest {
    @NotBlank(message = "Le contenu de l'avis est requis")
    private String content;
}
