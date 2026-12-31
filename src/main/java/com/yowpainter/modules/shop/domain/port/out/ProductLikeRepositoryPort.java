package com.yowpainter.modules.shop.domain.port.out;

import com.yowpainter.modules.shop.domain.model.ProductLike;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductLikeRepositoryPort {
    Optional<ProductLike> find(UUID userId, UUID productId);
    List<ProductLike> findByUser(UUID userId);
    ProductLike save(ProductLike like);
    void delete(ProductLike like);
}
