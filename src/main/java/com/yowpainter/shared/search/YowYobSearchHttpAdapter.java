package com.yowpainter.shared.search;

import com.yowpainter.config.KernelProperties;
import com.yowpainter.config.YowYobSearchProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Adaptateur HTTP fail-safe vers YowYob Search ({@code PUT/DELETE /api/index/{collection}/{id}}
 * et {@code POST /api/index/{collection}/_bulk}).
 * <p>
 * Les erreurs reseau ou HTTP sont journalisees en {@code WARN} mais ne remontent jamais
 * dans les flux metier (creation d'artiste, d'oeuvre ou d'evenement).
 * </p>
 */
@Slf4j
@Component
@Profile("!test")
public class YowYobSearchHttpAdapter implements YowYobSearchIndexPort {

    private final YowYobSearchProperties searchProperties;
    private final KernelProperties kernelProperties;
    private final RestClient restClient;

    public YowYobSearchHttpAdapter(
            YowYobSearchProperties searchProperties,
            KernelProperties kernelProperties) {
        this.searchProperties = searchProperties;
        this.kernelProperties = kernelProperties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @Override
    public void indexDocument(String collection, String id, Map<String, Object> document) {
        if (!isConfigured() || collection == null || id == null || document == null) {
            return;
        }
        String url = searchProperties.normalizedBaseUrl() + "/api/index/" + collection + "/" + id;
        try {
            restClient.put()
                    .uri(url)
                    .headers(this::applyHeaders)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(document)
                    .retrieve()
                    .toBodilessEntity();
            log.debug("[yowyob-search] Indexed {}/{}", collection, id);
        } catch (Exception ex) {
            log.warn("[yowyob-search] Failed to index {}/{}: {}", collection, id, ex.getMessage());
        }
    }

    @Override
    public void deleteDocument(String collection, String id) {
        if (!isConfigured() || collection == null || id == null) {
            return;
        }
        String url = searchProperties.normalizedBaseUrl() + "/api/index/" + collection + "/" + id;
        try {
            restClient.delete()
                    .uri(url)
                    .headers(this::applyHeaders)
                    .retrieve()
                    .toBodilessEntity();
            log.debug("[yowyob-search] Deleted {}/{}", collection, id);
        } catch (Exception ex) {
            log.warn("[yowyob-search] Failed to delete {}/{}: {}", collection, id, ex.getMessage());
        }
    }

    @Override
    public void bulkIndex(String collection, List<Map<String, Object>> documents) {
        if (!isConfigured() || collection == null || documents == null || documents.isEmpty()) {
            return;
        }
        String url = searchProperties.normalizedBaseUrl() + "/api/index/" + collection + "/_bulk";
        try {
            restClient.post()
                    .uri(url)
                    .headers(this::applyHeaders)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(documents)
                    .retrieve()
                    .toBodilessEntity();
            log.info("[yowyob-search] Bulk indexed {} documents in collection '{}'", documents.size(), collection);
        } catch (Exception ex) {
            log.warn("[yowyob-search] Failed to bulk index {} documents in '{}': {}",
                    documents.size(), collection, ex.getMessage());
        }
    }

    private boolean isConfigured() {
        return searchProperties != null
                && searchProperties.enabled()
                && !searchProperties.normalizedBaseUrl().isBlank()
                && kernelProperties != null
                && kernelProperties.clientId() != null && !kernelProperties.clientId().isBlank()
                && kernelProperties.apiKey() != null && !kernelProperties.apiKey().isBlank()
                && kernelProperties.tenantId() != null && !kernelProperties.tenantId().isBlank();
    }

    private void applyHeaders(HttpHeaders headers) {
        headers.set("X-Client-Id", kernelProperties.clientId());
        headers.set("X-Api-Key", kernelProperties.apiKey());
        headers.set("X-Tenant-Id", kernelProperties.tenantId());
    }
}
