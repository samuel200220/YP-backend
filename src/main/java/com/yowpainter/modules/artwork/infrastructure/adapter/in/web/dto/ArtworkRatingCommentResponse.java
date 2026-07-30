package com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

/** Commentaire d'une œuvre (module kernel ratings). */
public record ArtworkRatingCommentResponse(
        UUID id,
        String authorName,
        UUID authorId,
        String content,
        Instant createdAt,
        Instant updatedAt
) {}
