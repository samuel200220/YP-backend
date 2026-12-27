package com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto;

/** Corps de POST /api/artworks/{id}/like — isLike=true pour un like, false pour un dislike. */
public record ArtworkLikeRequest(boolean isLike) {}
