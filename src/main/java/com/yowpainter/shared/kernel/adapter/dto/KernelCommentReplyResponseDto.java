package com.yowpainter.shared.kernel.adapter.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

/**
 * Réponse à un commentaire du kernel (GET /api/v1/ratings/comment_replies/{commentId}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KernelCommentReplyResponseDto(
        UUID id,
        UUID commentId,
        String content,
        UUID replyByUserId,
        String replyByName,
        Instant createdAt,
        Instant updatedAt
) {}
