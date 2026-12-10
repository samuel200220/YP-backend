package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeMediaType;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class MediaResponse {
    private UUID id;
    private String url;
    private KnowledgeMediaType mediaType;
    private String caption;
}
