package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgePermissionException;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Arrays;

/**
 * Regles communes du cycle de vie des contenus (fiches et roadmaps).
 */
final class KnowledgeWorkflowRules {

    static final int MAX_PAGE_SIZE = 100;

    private KnowledgeWorkflowRules() {
    }

    /** Regle transverse : seul un artiste dont le compte est valide peut publier. */
    static void requireActiveArtist(Artist artist) {
        if (!ArtistRegistrationStatus.ACTIVE.equalsIgnoreCase(artist.getStatus())) {
            throw new KnowledgePermissionException("Seul un artiste dont le compte est valide peut publier du contenu");
        }
    }

    static void requireStatus(ContentStatus actual, String contentLabel, String action, ContentStatus... expected) {
        if (Arrays.stream(expected).noneMatch(status -> status == actual)) {
            throw new KnowledgeWorkflowException(contentLabel + " au statut " + actual + " ne peut pas etre " + action
                    + " (statut attendu : " + Arrays.toString(expected) + ")");
        }
    }

    /** sort = "recent" (defaut), "popular" ou "title". */
    static PageRequest pageRequest(int page, int size, String sort) {
        Sort order = switch (sort == null ? "recent" : sort.toLowerCase()) {
            case "popular" -> Sort.by(Sort.Direction.DESC, "viewCount");
            case "title" -> Sort.by(Sort.Direction.ASC, "title");
            default -> Sort.by(Sort.Direction.DESC, "publishedAt", "updatedAt");
        };
        return PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE), order);
    }

    static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
