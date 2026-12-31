package com.yowpainter.modules.knowledge.infrastructure.adapter.out.online;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowpainter.modules.knowledge.domain.model.OnlineReference;
import com.yowpainter.modules.knowledge.domain.port.out.OnlineReferencePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Interroge l'API publique de Wikipedia (sans cle). Seul le texte cherche est transmis. */
@Component
public class WikipediaReferenceAdapter implements OnlineReferencePort {

    private static final String SOURCE = "Wikipédia";

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiUrlTemplate;

    public WikipediaReferenceAdapter(
            @Value("${app.online-search.api-url:https://{language}.wikipedia.org/w/api.php}") String apiUrlTemplate) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(4));
        factory.setReadTimeout(Duration.ofSeconds(6));
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, "YowPainter/1.0 (art learning platform)")
                .build();
        this.apiUrlTemplate = apiUrlTemplate;
    }

    @Override
    public List<OnlineReference> search(String query, String language, int limit) {
        URI uri = UriComponentsBuilder.fromUriString(apiUrlTemplate.replace("{language}", language))
                .queryParam("action", "query")
                .queryParam("format", "json")
                .queryParam("generator", "search")
                .queryParam("gsrsearch", "{query}")
                .queryParam("gsrlimit", limit)
                .queryParam("prop", "extracts|info")
                .queryParam("exintro", 1)
                .queryParam("explaintext", 1)
                .queryParam("exsentences", 2)
                .queryParam("exlimit", "max")
                .queryParam("inprop", "url")
                .encode()
                .buildAndExpand(query)
                .toUri();
        try {
            String body = restClient.get().uri(uri).retrieve().body(String.class);
            return parse(objectMapper.readTree(body));
        } catch (RestClientException | IOException ex) {
            throw new ResourceAccessException("Recherche en ligne indisponible : " + ex.getMessage());
        }
    }

    private List<OnlineReference> parse(JsonNode root) {
        List<JsonNode> pages = new ArrayList<>();
        root.path("query").path("pages").forEach(pages::add);
        // "index" porte le rang de pertinence ; l'ordre des cles de la reponse ne le respecte pas.
        pages.sort(Comparator.comparingInt(page -> page.path("index").asInt()));
        return pages.stream()
                .filter(page -> page.hasNonNull("title") && page.path("fullurl").asText().startsWith("https://"))
                .map(page -> new OnlineReference(
                        page.path("title").asText(),
                        page.path("extract").asText("").strip(),
                        page.path("fullurl").asText(),
                        SOURCE))
                .toList();
    }
}
