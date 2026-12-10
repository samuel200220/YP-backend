package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import lombok.Data;

import java.util.UUID;

/** Exactement un des deux champs doit etre renseigne. */
@Data
public class QuestionLinkRequest {
    private UUID sheetId;
    private UUID roadmapId;
}
