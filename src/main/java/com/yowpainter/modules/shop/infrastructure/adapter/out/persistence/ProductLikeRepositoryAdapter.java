package com.yowpainter.modules.shop.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.shop.domain.model.ProductLike;
import com.yowpainter.modules.shop.domain.port.out.ProductLikeRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProductLikeRepositoryAdapter implements ProductLikeRepositoryPort {

    private final ProductLikeJpaRepository jpaRepository;

    @Override
    public Optional<ProductLike> find(UUID userId, UUID productId) {
        return jpaRepository.findByUserIdAndProductId(userId, productId);
    }

    @Override
    public List<ProductLike> findByUser(UUID userId) {
        return jpaRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    public ProductLike save(ProductLike like) {
        return jpaRepository.save(like);
    }

    @Override
    public void delete(ProductLike like) {
        jpaRepository.delete(like);
    }
}
