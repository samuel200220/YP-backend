package com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/** Corps de POST /api/artworks/{id}/comments. */
public record ArtworkRatingCommentRequest(@NotBlank String content) {}
