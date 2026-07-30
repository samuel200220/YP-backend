package com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class RateApplicationRequest {
    @Min(value = 1, message = "La note minimale est 1")
    @Max(value = 5, message = "La note maximale est 5")
    private int score;

    /** Retour libre optionnel accompagnant la note. */
    private String feedback;
}
