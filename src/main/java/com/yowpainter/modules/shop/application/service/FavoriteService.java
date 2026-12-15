package com.yowpainter.modules.shop.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.artwork.domain.model.Artwork;
import com.yowpainter.modules.artwork.domain.port.out.ArtworkLikeRepositoryPort;
import com.yowpainter.modules.shop.domain.model.ProductLike;
import com.yowpainter.modules.shop.domain.port.out.ProductLikeRepositoryPort;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.FavoritesResponse;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.ProductResponse;
import com.yowpainter.shared.context.OrganizationContext;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** « J'aime » d'un utilisateur : oeuvres (dans le schema de chaque peintre) et articles de boutique. */
@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final ProductLikeRepositoryPort productLikes;
    private final ArtworkLikeRepositoryPort artworkLikes;
    private final ShopService shopService;
    private final ArtistRepositoryPort artistRepository;
    private final TenantTransactionExecutor tenantTransactionExecutor;

    /** @return true si l'article est maintenant aime */
    public boolean toggleProduct(UUID userId, UUID productId) {
        var existing = productLikes.find(userId, productId);
        if (existing.isPresent()) {
            productLikes.delete(existing.get());
            return false;
        }
        if (shopService.getAllPublicProducts().stream().noneMatch(p -> p.getId().equals(productId))) {
            throw new IllegalArgumentException("Article introuvable");
        }
        productLikes.save(ProductLike.builder().userId(userId).productId(productId).build());
        return true;
    }

    public FavoritesResponse list(UUID userId) {
        List<FavoritesResponse.LikedArtwork> artworks = new ArrayList<>();
        for (Artist artist : artistRepository.findByStatus("ACTIVE")) {
            if (artist.getOrganizationId() == null) continue;
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                artworks.addAll(tenantTransactionExecutor.execute(() -> artworkLikes.findByUserId(userId).stream()
                        .map(like -> toLiked(like.getArtwork(), artist))
                        .toList()));
            } catch (Exception ex) {
                log.error("Favoris illisibles pour l'organisation {}", artist.getOrganizationId(), ex);
            } finally {
                OrganizationContext.clear();
            }
        }

        Map<UUID, ProductResponse> catalogue = shopService.getAllPublicProducts().stream()
                .collect(Collectors.toMap(ProductResponse::getId, Function.identity(), (a, b) -> a));
        List<ProductResponse> products = productLikes.findByUser(userId).stream()
                .map(like -> catalogue.get(like.getProductId()))
                .filter(java.util.Objects::nonNull)
                .toList();
        return new FavoritesResponse(artworks, products);
    }

    private static FavoritesResponse.LikedArtwork toLiked(Artwork artwork, Artist artist) {
        String image = artwork.getImages() == null || artwork.getImages().isEmpty()
                ? null : artwork.getImages().get(0).getImageUrl();
        return new FavoritesResponse.LikedArtwork(artwork.getId(), artist.getId(), artist.getSlug(),
                artist.getArtistName(), artwork.getTitle(), image, artwork.getLikeCount());
    }
}
