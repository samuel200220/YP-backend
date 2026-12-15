package com.yowpainter.modules.shop.infrastructure.adapter.in.web;

import com.yowpainter.modules.shop.application.service.FavoriteService;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.FavoritesResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/me/likes")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('BUYER', 'ARTIST')")
@Tag(name = "Favorites", description = "Oeuvres et articles aimes")
public class FavoriteController {

    private final FavoriteService favoriteService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @GetMapping
    @Operation(summary = "Mes oeuvres et articles aimes")
    public ResponseEntity<FavoritesResponse> list(Authentication authentication) {
        return ResponseEntity.ok(favoriteService.list(authenticatedUserResolver.requireUserId(authentication)));
    }

    @PostMapping("/products/{id}")
    @Operation(summary = "Aimer ou ne plus aimer un article")
    public ResponseEntity<Map<String, Boolean>> toggleProduct(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(Map.of("liked",
                favoriteService.toggleProduct(authenticatedUserResolver.requireUserId(authentication), id)));
    }
}
