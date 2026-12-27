package com.yowpainter.modules.search.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.artwork.domain.model.Artwork;
import com.yowpainter.modules.artwork.domain.model.ArtworkImage;
import com.yowpainter.modules.artwork.domain.model.ArtworkStatus;
import com.yowpainter.modules.artwork.domain.port.out.ArtworkRepositoryPort;
import com.yowpainter.modules.event.domain.model.Event;
import com.yowpainter.modules.event.domain.model.EventStatus;
import com.yowpainter.modules.event.domain.port.out.EventRepositoryPort;
import com.yowpainter.shared.context.OrganizationContext;
import com.yowpainter.shared.search.YowYobSearchIndexPort;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Synchronise les donnees propres a YowPainter (artistes, oeuvres publiees,
 * evenements geolocalises) vers le moteur de recherche global YowYob Search.
 * <p>
 * Les entites du noyau (organisations, produits synchronises, factures) sont deja
 * indexees automatiquement par le Kernel. L'indexation est executee apres commit
 * de maniere asynchrone et non bloquante afin de ne jamais impacter les requetes metier.
 * </p>
 */
@Slf4j
@Service
public class YowYobSearchSyncService {

    public static final String COLLECTION_ARTISTS = "artists";
    public static final String COLLECTION_ARTWORKS = "artworks";
    public static final String COLLECTION_EVENTS = "events";

    private static final int BULK_BATCH_SIZE = 100;

    private final YowYobSearchIndexPort searchIndexPort;
    private final ArtistRepositoryPort artistRepository;
    private final ArtworkRepositoryPort artworkRepository;
    private final EventRepositoryPort eventRepository;
    private final TenantTransactionExecutor tenantTransactionExecutor;
    private final ExecutorService executor;
    private final boolean asyncEnabled;

    @Autowired
    public YowYobSearchSyncService(
            YowYobSearchIndexPort searchIndexPort,
            ArtistRepositoryPort artistRepository,
            ArtworkRepositoryPort artworkRepository,
            EventRepositoryPort eventRepository,
            TenantTransactionExecutor tenantTransactionExecutor) {
        this(searchIndexPort, artistRepository, artworkRepository, eventRepository, tenantTransactionExecutor, true);
    }

    YowYobSearchSyncService(
            YowYobSearchIndexPort searchIndexPort,
            ArtistRepositoryPort artistRepository,
            ArtworkRepositoryPort artworkRepository,
            EventRepositoryPort eventRepository,
            TenantTransactionExecutor tenantTransactionExecutor,
            boolean asyncEnabled) {
        this.searchIndexPort = searchIndexPort;
        this.artistRepository = artistRepository;
        this.artworkRepository = artworkRepository;
        this.eventRepository = eventRepository;
        this.tenantTransactionExecutor = tenantTransactionExecutor;
        this.asyncEnabled = asyncEnabled;
        this.executor = asyncEnabled
                ? Executors.newFixedThreadPool(2, r -> {
                    Thread t = new Thread(r, "yowyob-search-sync");
                    t.setDaemon(true);
                    return t;
                })
                : null;
    }

    @PreDestroy
    void shutdown() {
        if (executor != null) {
            executor.shutdown();
        }
    }

    public void syncArtist(Artist artist) {
        if (artist == null || artist.getId() == null) {
            return;
        }
        String id = artist.getId().toString();
        if ("ACTIVE".equalsIgnoreCase(artist.getStatus())) {
            Map<String, Object> doc = toArtistDocument(artist);
            runAfterCommit(() -> searchIndexPort.indexDocument(COLLECTION_ARTISTS, id, doc));
        } else {
            runAfterCommit(() -> searchIndexPort.deleteDocument(COLLECTION_ARTISTS, id));
        }
    }

    public void deleteArtist(UUID artistId) {
        if (artistId == null) {
            return;
        }
        String id = artistId.toString();
        runAfterCommit(() -> searchIndexPort.deleteDocument(COLLECTION_ARTISTS, id));
    }

    public void syncArtwork(Artwork artwork, Artist artist) {
        if (artwork == null || artwork.getId() == null) {
            return;
        }
        String id = artwork.getId().toString();
        if (isPublicArtwork(artwork)) {
            Map<String, Object> doc = toArtworkDocument(artwork, artist);
            runAfterCommit(() -> searchIndexPort.indexDocument(COLLECTION_ARTWORKS, id, doc));
        } else {
            runAfterCommit(() -> searchIndexPort.deleteDocument(COLLECTION_ARTWORKS, id));
        }
    }

    public void deleteArtwork(UUID artworkId) {
        if (artworkId == null) {
            return;
        }
        String id = artworkId.toString();
        runAfterCommit(() -> searchIndexPort.deleteDocument(COLLECTION_ARTWORKS, id));
    }

    public void syncEvent(Event event, Artist artist) {
        if (event == null || event.getId() == null) {
            return;
        }
        String id = event.getId().toString();
        if (isPublicEvent(event)) {
            Map<String, Object> doc = toEventDocument(event, artist);
            runAfterCommit(() -> searchIndexPort.indexDocument(COLLECTION_EVENTS, id, doc));
        } else {
            runAfterCommit(() -> searchIndexPort.deleteDocument(COLLECTION_EVENTS, id));
        }
    }

    public void deleteEvent(UUID eventId) {
        if (eventId == null) {
            return;
        }
        String id = eventId.toString();
        runAfterCommit(() -> searchIndexPort.deleteDocument(COLLECTION_EVENTS, id));
    }

    /**
     * Reindexe par lots ({@code POST /api/index/{collection}/_bulk}) toutes les donnees
     * publiques existantes : artistes actifs, oeuvres publiees et evenements ouverts.
     */
    public Map<String, Integer> reindexAll() {
        List<Artist> activeArtists = artistRepository.findByStatus("ACTIVE");

        List<Map<String, Object>> artistDocs = new ArrayList<>();
        List<Map<String, Object>> artworkDocs = new ArrayList<>();
        List<Map<String, Object>> eventDocs = new ArrayList<>();

        for (Artist artist : activeArtists) {
            if (artist.getId() != null) {
                artistDocs.add(toArtistDocument(artist));
            }
            if (artist.getOrganizationId() == null) {
                continue;
            }
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                tenantTransactionExecutor.execute(() -> {
                    for (Artwork artwork : artworkRepository.findPublicArtworks()) {
                        if (artwork.getId() != null) {
                            artworkDocs.add(toArtworkDocument(artwork, artist));
                        }
                    }
                    for (Event event : eventRepository.findByArtistId(artist.getId())) {
                        if (event.getId() != null && isPublicEvent(event)) {
                            eventDocs.add(toEventDocument(event, artist));
                        }
                    }
                });
            } catch (Exception ex) {
                log.warn("[yowyob-search] Reindex skipped for tenant {}: {}", artist.getOrganizationId(), ex.getMessage());
            } finally {
                OrganizationContext.clear();
            }
        }

        bulkSendInBatches(COLLECTION_ARTISTS, artistDocs);
        bulkSendInBatches(COLLECTION_ARTWORKS, artworkDocs);
        bulkSendInBatches(COLLECTION_EVENTS, eventDocs);

        Map<String, Integer> summary = new LinkedHashMap<>();
        summary.put("artistsIndexed", artistDocs.size());
        summary.put("artworksIndexed", artworkDocs.size());
        summary.put("eventsIndexed", eventDocs.size());
        return summary;
    }

    private void bulkSendInBatches(String collection, List<Map<String, Object>> documents) {
        for (int i = 0; i < documents.size(); i += BULK_BATCH_SIZE) {
            int end = Math.min(i + BULK_BATCH_SIZE, documents.size());
            searchIndexPort.bulkIndex(collection, documents.subList(i, end));
        }
    }

    private boolean isPublicArtwork(Artwork artwork) {
        return artwork.getStatus() == ArtworkStatus.PUBLISHED
                || artwork.getStatus() == ArtworkStatus.ON_SALE;
    }

    private boolean isPublicEvent(Event event) {
        return event.getStatus() == EventStatus.PUBLISHED
                || event.getStatus() == EventStatus.ONGOING
                || event.getStatus() == EventStatus.FULL;
    }

    Map<String, Object> toArtistDocument(Artist artist) {
        Map<String, Object> doc = new LinkedHashMap<>();
        String displayName = (artist.getArtistName() != null && !artist.getArtistName().isBlank())
                ? artist.getArtistName()
                : ((artist.getFirstName() != null ? artist.getFirstName() : "") + " "
                        + (artist.getLastName() != null ? artist.getLastName() : "")).trim();
        doc.put("id", artist.getId().toString());
        doc.put("name", displayName);
        doc.put("title", displayName);
        putIfNonNull(doc, "slug", artist.getSlug());
        putIfNonNull(doc, "description", artist.getBio());
        putIfNonNull(doc, "location", artist.getLocation());
        putIfNonNull(doc, "profilePictureUrl", artist.getProfilePictureUrl());
        putIfNonNull(doc, "bannerUrl", artist.getBannerUrl());
        if (artist.getOrganizationId() != null) {
            doc.put("organizationId", artist.getOrganizationId().toString());
        }
        doc.put("platform", "yowpainter");
        return doc;
    }

    Map<String, Object> toArtworkDocument(Artwork artwork, Artist artist) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("id", artwork.getId().toString());
        doc.put("title", artwork.getTitle());
        doc.put("name", artwork.getTitle());
        putIfNonNull(doc, "description", artwork.getDescription());
        if (artwork.getTechnique() != null) {
            doc.put("technique", artwork.getTechnique().name());
        }
        if (artwork.getStyle() != null) {
            doc.put("style", artwork.getStyle().name());
        }
        putIfNonNull(doc, "dimensions", artwork.getDimensions());
        if (artwork.getTags() != null && !artwork.getTags().isEmpty()) {
            doc.put("tags", new ArrayList<>(artwork.getTags()));
        }
        if (artwork.getStatus() != null) {
            doc.put("status", artwork.getStatus().name());
        }
        if (artwork.getArtistId() != null) {
            doc.put("artistId", artwork.getArtistId().toString());
        }
        if (artist != null) {
            putIfNonNull(doc, "artistName", artist.getArtistName());
            putIfNonNull(doc, "artistSlug", artist.getSlug());
            putIfNonNull(doc, "location", artist.getLocation());
        }
        if (artwork.getOrganizationId() != null) {
            doc.put("organizationId", artwork.getOrganizationId().toString());
        }
        String primaryImage = resolvePrimaryImage(artwork);
        putIfNonNull(doc, "imageUrl", primaryImage);
        doc.put("platform", "yowpainter");
        return doc;
    }

    Map<String, Object> toEventDocument(Event event, Artist artist) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("id", event.getId().toString());
        doc.put("name", event.getName());
        doc.put("title", event.getName());
        putIfNonNull(doc, "description", event.getDescription());
        putIfNonNull(doc, "location", event.getLocation());
        putIfNonNull(doc, "latitude", event.getLatitude());
        putIfNonNull(doc, "longitude", event.getLongitude());
        if (event.getType() != null) {
            doc.put("type", event.getType().name());
        }
        if (event.getTicketPrice() != null) {
            doc.put("price", event.getTicketPrice());
            doc.put("ticketPrice", event.getTicketPrice());
            doc.put("currency", "XAF");
        }
        if (event.getStartDateTime() != null) {
            doc.put("startDateTime", event.getStartDateTime().toString());
        }
        if (event.getEndDateTime() != null) {
            doc.put("endDateTime", event.getEndDateTime().toString());
        }
        if (event.getStatus() != null) {
            doc.put("status", event.getStatus().name());
        }
        putIfNonNull(doc, "posterUrl", event.getPosterUrl());
        if (event.getArtistId() != null) {
            doc.put("artistId", event.getArtistId().toString());
        }
        if (artist != null) {
            putIfNonNull(doc, "artistName", artist.getArtistName());
            putIfNonNull(doc, "artistSlug", artist.getSlug());
            if (artist.getOrganizationId() != null) {
                doc.put("organizationId", artist.getOrganizationId().toString());
            }
        }
        doc.put("platform", "yowpainter");
        return doc;
    }

    private String resolvePrimaryImage(Artwork artwork) {
        if (artwork.getImages() == null || artwork.getImages().isEmpty()) {
            return null;
        }
        return artwork.getImages().stream()
                .filter(ArtworkImage::isPrimary)
                .map(ArtworkImage::getImageUrl)
                .findFirst()
                .orElse(artwork.getImages().get(0).getImageUrl());
    }

    private void putIfNonNull(Map<String, Object> map, String key, Object value) {
        if (value != null) {
            if (value instanceof String s && s.isBlank()) {
                return;
            }
            map.put(key, value);
        }
    }

    private void runAfterCommit(Runnable action) {
        Runnable safeAction = () -> {
            try {
                action.run();
            } catch (Exception ex) {
                log.warn("[yowyob-search] Async sync error ignored: {}", ex.getMessage());
            }
        };
        Runnable dispatch = () -> {
            if (asyncEnabled && executor != null && !executor.isShutdown()) {
                executor.submit(safeAction);
            } else {
                safeAction.run();
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatch.run();
                }
            });
        } else {
            dispatch.run();
        }
    }
}
