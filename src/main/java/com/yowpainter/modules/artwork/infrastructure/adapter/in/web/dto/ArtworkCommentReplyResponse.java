package com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

/** Réponse à un commentaire d'œuvre (module kernel ratings). */
public record ArtworkCommentReplyResponse(
        UUID id,
        UUID commentId,
        String authorName,
        UUID authorId,
        String content,
        Instant createdAt
) {}
