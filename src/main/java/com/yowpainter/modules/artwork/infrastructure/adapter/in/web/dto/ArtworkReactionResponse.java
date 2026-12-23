package com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto;

/** État des réactions (kernel ratings) d'une œuvre pour l'utilisateur courant. */
public record ArtworkReactionResponse(
        int totalLikes,
        int totalDislikes,
        boolean hasLiked,
        boolean hasDisliked
) {}
