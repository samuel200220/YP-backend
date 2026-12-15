package com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto;

import java.util.List;
import java.util.UUID;

public record FavoritesResponse(List<LikedArtwork> artworks, List<ProductResponse> products) {

    public record LikedArtwork(UUID id, UUID artistId, String artistSlug, String artistName,
                               String title, String imageUrl, int likeCount) {
    }
}
