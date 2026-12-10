package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.AuthorSummary;
import com.yowpainter.shared.utils.UrlSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resout l'identite publique de l'auteur d'un contenu (nom d'artiste, slug, avatar).
 */
@Component
@RequiredArgsConstructor
public class KnowledgeAuthorResolver {

    private final AppUserRepositoryPort appUserRepository;

    public AuthorSummary resolve(UUID authorId) {
        return resolve(authorId, null);
    }

    /** Variante avec cache local, a utiliser lors du mapping d'une liste. */
    public AuthorSummary resolve(UUID authorId, Map<UUID, AuthorSummary> cache) {
        if (authorId == null) {
            return null;
        }
        if (cache != null && cache.containsKey(authorId)) {
            return cache.get(authorId);
        }
        AuthorSummary summary = appUserRepository.findById(authorId)
                .map(this::toSummary)
                .orElseGet(() -> AuthorSummary.builder().id(authorId).name("Auteur inconnu").build());
        if (cache != null) {
            cache.put(authorId, summary);
        }
        return summary;
    }

    public Map<UUID, AuthorSummary> newCache() {
        return new ConcurrentHashMap<>();
    }

    private AuthorSummary toSummary(AppUser user) {
        String name;
        String slug = null;
        if (user instanceof Artist artist) {
            name = artist.getArtistName();
            slug = artist.getSlug();
        } else {
            name = ((user.getFirstName() != null ? user.getFirstName() : "") + " "
                    + (user.getLastName() != null ? user.getLastName() : "")).trim();
        }
        if (name == null || name.isBlank()) {
            name = "Auteur";
        }
        return AuthorSummary.builder()
                .id(user.getId())
                .name(name)
                .slug(slug)
                .avatarUrl(UrlSanitizer.sanitizeFileUrl(user.getProfilePictureUrl()))
                .build();
    }
}
