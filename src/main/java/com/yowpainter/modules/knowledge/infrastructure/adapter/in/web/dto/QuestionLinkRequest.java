package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.UUID;

/** Exactement un des trois champs doit etre renseigne. */
@Data
public class QuestionLinkRequest {
    private UUID sheetId;
    private UUID roadmapId;
    @Size(max = 2000, message = "La reponse ne doit pas depasser 2000 caracteres")
    private String answerText;
}
