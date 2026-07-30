package com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class AppTestimonialResponse {
    private UUID id;
    private String authorName;
    private String content;
    private Instant createdAt;
}
