package com.yowpainter.modules.shop.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.shop.domain.model.ProductLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductLikeJpaRepository extends JpaRepository<ProductLike, UUID> {
    Optional<ProductLike> findByUserIdAndProductId(UUID userId, UUID productId);
    List<ProductLike> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
