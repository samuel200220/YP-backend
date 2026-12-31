package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.OnlineReference;
import com.yowpainter.modules.knowledge.domain.port.out.OnlineReferencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Recherche complementaire en ligne, proposee quand la plateforme n'a pas la fiche ou la
 * roadmap demandee. Les resultats ne sont ni stockes ni publies sur la plateforme.
 */
@Service
@RequiredArgsConstructor
public class OnlineSearchService {

    static final int MIN_QUERY_LENGTH = 2;
    static final int MAX_QUERY_LENGTH = 100;
    static final int RESULT_LIMIT = 5;
    static final String DEFAULT_LANGUAGE = "fr";

    private static final Set<String> LANGUAGES = Set.of("fr", "en", "de");
    private static final Set<String> CONTEXT_WORDS = Set.of("peinture", "painting", "malerei");

    private final OnlineReferencePort onlineReferences;

    public List<OnlineReference> search(String query, String language) {
        String q = query == null ? "" : query.strip().replaceAll("\\s+", " ");
        if (q.length() < MIN_QUERY_LENGTH || q.length() > MAX_QUERY_LENGTH) {
            throw new IllegalArgumentException("La recherche doit contenir entre "
                    + MIN_QUERY_LENGTH + " et " + MAX_QUERY_LENGTH + " caracteres");
        }
        String lang = language == null ? DEFAULT_LANGUAGE : language.toLowerCase(Locale.ROOT);
        if (!LANGUAGES.contains(lang)) {
            lang = DEFAULT_LANGUAGE;
        }

        // On cherche d'abord dans le contexte de la peinture ("glacis" est aussi un terme militaire),
        // puis sans contexte si cela ne donne rien.
        String context = switch (lang) {
            case "en" -> "painting";
            case "de" -> "Malerei";
            default -> "peinture";
        };
        boolean alreadyInContext = CONTEXT_WORDS.stream()
                .anyMatch(q.toLowerCase(Locale.ROOT)::contains);
        if (!alreadyInContext) {
            List<OnlineReference> inContext = onlineReferences.search(q + " " + context, lang, RESULT_LIMIT);
            if (!inContext.isEmpty()) {
                return inContext;
            }
        }
        return onlineReferences.search(q, lang, RESULT_LIMIT);
    }
}
