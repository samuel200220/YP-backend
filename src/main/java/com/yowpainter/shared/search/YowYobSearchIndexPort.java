package com.yowpainter.shared.search;

import java.util.List;
import java.util.Map;

/**
 * Port sortant vers le moteur d'indexation YowYob Search ({@code https://search-dev.yowyob.com}).
 * <p>
 * Tous les appels sont serveur-a-serveur avec les en-tetes {@code X-Client-Id},
 * {@code X-Api-Key} et {@code X-Tenant-Id} ; la cle ne quitte jamais le backend.
 * </p>
 */
public interface YowYobSearchIndexPort {

    /** {@code PUT /api/index/{collection}/{id}} */
    void indexDocument(String collection, String id, Map<String, Object> document);

    /** {@code DELETE /api/index/{collection}/{id}} */
    void deleteDocument(String collection, String id);

    /** {@code POST /api/index/{collection}/_bulk} (chaque document contient un champ {@code id}) */
    void bulkIndex(String collection, List<Map<String, Object>> documents);
}
