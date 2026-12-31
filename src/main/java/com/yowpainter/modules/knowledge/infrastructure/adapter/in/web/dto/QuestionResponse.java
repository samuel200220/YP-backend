package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.QuestionStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class QuestionResponse {
    private UUID id;
    private String text;
    private String authorName;
    private QuestionStatus status;
    private String answerText;
    private UUID sheetId;
    private String sheetSlug;
    private UUID roadmapId;
    private String roadmapSlug;
    private LocalDateTime createdAt;
    private LocalDateTime answeredAt;
}
