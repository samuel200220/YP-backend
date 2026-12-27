package com.yowpainter.modules.search.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.artwork.domain.model.Artwork;
import com.yowpainter.modules.artwork.domain.model.ArtworkImage;
import com.yowpainter.modules.artwork.domain.model.ArtworkStatus;
import com.yowpainter.modules.artwork.domain.model.ArtworkStyle;
import com.yowpainter.modules.artwork.domain.model.ArtworkTechnique;
import com.yowpainter.modules.artwork.domain.port.out.ArtworkRepositoryPort;
import com.yowpainter.modules.event.domain.model.Event;
import com.yowpainter.modules.event.domain.model.EventStatus;
import com.yowpainter.modules.event.domain.model.EventType;
import com.yowpainter.modules.event.domain.port.out.EventRepositoryPort;
import com.yowpainter.shared.search.YowYobSearchIndexPort;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class YowYobSearchSyncServiceTest {

    @Mock
    private YowYobSearchIndexPort searchIndexPort;

    @Mock
    private ArtistRepositoryPort artistRepository;

    @Mock
    private ArtworkRepositoryPort artworkRepository;

    @Mock
    private EventRepositoryPort eventRepository;

    private YowYobSearchSyncService syncService;

    @BeforeEach
    void setUp() {
        syncService = new YowYobSearchSyncService(
                searchIndexPort,
                artistRepository,
                artworkRepository,
                eventRepository,
                new TenantTransactionExecutor(),
                false
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void syncArtist_indexesActiveArtistAndDeletesNonActive() {
        UUID artistId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        Artist active = Artist.builder()
                .id(artistId)
                .artistName("SeanArt")
                .slug("seanart")
                .bio("Peintre contemporain a Yaounde")
                .location("Yaounde")
                .organizationId(orgId)
                .status("ACTIVE")
                .build();

        syncService.syncArtist(active);

        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(searchIndexPort).indexDocument(eq("artists"), eq(artistId.toString()), captor.capture());
        Map<String, Object> doc = captor.getValue();
        assertThat(doc.get("id")).isEqualTo(artistId.toString());
        assertThat(doc.get("name")).isEqualTo("SeanArt");
        assertThat(doc.get("title")).isEqualTo("SeanArt");
        assertThat(doc.get("slug")).isEqualTo("seanart");
        assertThat(doc.get("location")).isEqualTo("Yaounde");
        assertThat(doc.get("platform")).isEqualTo("yowpainter");

        active.setStatus("SUSPENDED");
        syncService.syncArtist(active);
        verify(searchIndexPort).deleteDocument("artists", artistId.toString());
        verifyNoMoreInteractions(searchIndexPort);
    }

    @Test
    @SuppressWarnings("unchecked")
    void syncArtwork_indexesPublicArtworkAndDeletesDraftOrSuspended() {
        UUID artistId = UUID.randomUUID();
        UUID artworkId = UUID.randomUUID();
        Artist artist = Artist.builder()
                .id(artistId)
                .artistName("SeanArt")
                .slug("seanart")
                .location("Douala")
                .status("ACTIVE")
                .build();

        Artwork artwork = Artwork.builder()
                .id(artworkId)
                .artistId(artistId)
                .title("Soleil sur le Wouri")
                .description("Huile sur toile")
                .technique(ArtworkTechnique.OIL)
                .style(ArtworkStyle.CONTEMPORARY)
                .status(ArtworkStatus.PUBLISHED)
                .images(new ArrayList<>(List.of(
                        ArtworkImage.builder().imageUrl("https://cdn.example/img.jpg").isPrimary(true).sortOrder(0).build()
                )))
                .build();

        syncService.syncArtwork(artwork, artist);

        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(searchIndexPort).indexDocument(eq("artworks"), eq(artworkId.toString()), captor.capture());
        Map<String, Object> doc = captor.getValue();
        assertThat(doc.get("id")).isEqualTo(artworkId.toString());
        assertThat(doc.get("title")).isEqualTo("Soleil sur le Wouri");
        assertThat(doc.get("name")).isEqualTo("Soleil sur le Wouri");
        assertThat(doc.get("artistName")).isEqualTo("SeanArt");
        assertThat(doc.get("artistSlug")).isEqualTo("seanart");
        assertThat(doc.get("imageUrl")).isEqualTo("https://cdn.example/img.jpg");
        assertThat(doc.get("technique")).isEqualTo("OIL");
        assertThat(doc.get("style")).isEqualTo("CONTEMPORARY");

        artwork.setStatus(ArtworkStatus.SUSPENDED);
        syncService.syncArtwork(artwork, artist);
        verify(searchIndexPort).deleteDocument("artworks", artworkId.toString());
        verifyNoMoreInteractions(searchIndexPort);
    }

    @Test
    @SuppressWarnings("unchecked")
    void syncEvent_indexesGeolocatedPublishedEventAndDeletesCancelled() {
        UUID artistId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        Artist artist = Artist.builder()
                .id(artistId)
                .artistName("SeanArt")
                .slug("seanart")
                .status("ACTIVE")
                .build();

        Event event = Event.builder()
                .id(eventId)
                .artistId(artistId)
                .name("Vernissage Yaounde")
                .description("Exposition collective")
                .location("Yaounde, Bastos")
                .latitude(3.8667)
                .longitude(11.5167)
                .type(EventType.EXHIBITION)
                .ticketPrice(BigDecimal.valueOf(5000))
                .startDateTime(LocalDateTime.of(2026, 12, 1, 18, 0))
                .status(EventStatus.PUBLISHED)
                .build();

        syncService.syncEvent(event, artist);

        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(searchIndexPort).indexDocument(eq("events"), eq(eventId.toString()), captor.capture());
        Map<String, Object> doc = captor.getValue();
        assertThat(doc.get("id")).isEqualTo(eventId.toString());
        assertThat(doc.get("name")).isEqualTo("Vernissage Yaounde");
        assertThat(doc.get("title")).isEqualTo("Vernissage Yaounde");
        assertThat(doc.get("latitude")).isEqualTo(3.8667);
        assertThat(doc.get("longitude")).isEqualTo(11.5167);
        assertThat(doc.get("price")).isEqualTo(BigDecimal.valueOf(5000));
        assertThat(doc.get("currency")).isEqualTo("XAF");

        event.setStatus(EventStatus.CANCELLED);
        syncService.syncEvent(event, artist);
        verify(searchIndexPort).deleteDocument("events", eventId.toString());
        verifyNoMoreInteractions(searchIndexPort);
    }

    @Test
    @SuppressWarnings("unchecked")
    void reindexAll_bulkIndexesArtistsArtworksAndPublicEvents() {
        UUID artistId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID artworkId = UUID.randomUUID();
        UUID publishedEventId = UUID.randomUUID();
        UUID cancelledEventId = UUID.randomUUID();

        Artist artist = Artist.builder()
                .id(artistId)
                .organizationId(orgId)
                .artistName("SeanArt")
                .slug("seanart")
                .status("ACTIVE")
                .build();

        Artwork artwork = Artwork.builder()
                .id(artworkId)
                .artistId(artistId)
                .organizationId(orgId)
                .title("Toile 1")
                .status(ArtworkStatus.ON_SALE)
                .build();

        Event publishedEvent = Event.builder()
                .id(publishedEventId)
                .artistId(artistId)
                .name("Expo 1")
                .latitude(3.86)
                .longitude(11.52)
                .status(EventStatus.PUBLISHED)
                .build();

        Event cancelledEvent = Event.builder()
                .id(cancelledEventId)
                .artistId(artistId)
                .name("Expo Annulee")
                .status(EventStatus.CANCELLED)
                .build();

        when(artistRepository.findByStatus("ACTIVE")).thenReturn(List.of(artist));
        when(artworkRepository.findPublicArtworks()).thenReturn(List.of(artwork));
        when(eventRepository.findByArtistId(artistId)).thenReturn(List.of(publishedEvent, cancelledEvent));

        Map<String, Integer> summary = syncService.reindexAll();

        assertThat(summary)
                .containsEntry("artistsIndexed", 1)
                .containsEntry("artworksIndexed", 1)
                .containsEntry("eventsIndexed", 1);

        ArgumentCaptor<List<Map<String, Object>>> artistsCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<Map<String, Object>>> artworksCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<Map<String, Object>>> eventsCaptor = ArgumentCaptor.forClass(List.class);

        verify(searchIndexPort).bulkIndex(eq("artists"), artistsCaptor.capture());
        verify(searchIndexPort).bulkIndex(eq("artworks"), artworksCaptor.capture());
        verify(searchIndexPort).bulkIndex(eq("events"), eventsCaptor.capture());

        assertThat(artistsCaptor.getValue()).hasSize(1);
        assertThat(artistsCaptor.getValue().get(0).get("id")).isEqualTo(artistId.toString());
        assertThat(artworksCaptor.getValue()).hasSize(1);
        assertThat(artworksCaptor.getValue().get(0).get("id")).isEqualTo(artworkId.toString());
        assertThat(eventsCaptor.getValue()).hasSize(1);
        assertThat(eventsCaptor.getValue().get(0).get("id")).isEqualTo(publishedEventId.toString());
    }
}
