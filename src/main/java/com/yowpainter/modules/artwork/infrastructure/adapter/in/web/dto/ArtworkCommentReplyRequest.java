package com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/** Corps de POST /api/artworks/comments/{commentId}/replies. */
public record ArtworkCommentReplyRequest(@NotBlank String content) {}
