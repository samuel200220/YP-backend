package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PainterMapPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class KnowledgePainterMapServiceTest {

    @Mock private ArtistRepositoryPort artistRepository;
    @Mock private KnowledgeSheetRepositoryPort sheetRepository;

    private KnowledgePainterMapService service;
    private Artist marie;
    private Artist paul;

    @BeforeEach
    void setUp() {
        service = new KnowledgePainterMapService(artistRepository, sheetRepository);
        marie = artist("Marie Durand", "marie-durand", "Yaoundé", "ACTIVE", 3.87, 11.52, "Aquarelle, Huile");
        paul = artist("Paul Biya", "paul", "Douala", "ACTIVE", 4.05, 9.70, "Fresque");
        Artist noCoordinates = artist("Sans carte", "sans-carte", "Bafoussam", "ACTIVE", null, null, "Huile");
        Artist suspended = artist("Suspendu", "suspendu", "Kribi", "SUSPENDED", 2.9, 9.9, "Huile");
        Artist pending = artist("En attente", "attente", "Limbe", "PENDING", 4.0, 9.2, "Huile");
        lenient().when(artistRepository.findAll()).thenReturn(List.of(paul, marie, noCoordinates, suspended, pending));
        lenient().when(sheetRepository.findByStatus(ContentStatus.PUBLISHED)).thenReturn(List.of(
                KnowledgeSheet.builder().authorId(marie.getId()).build(),
                KnowledgeSheet.builder().authorId(marie.getId()).build(),
                KnowledgeSheet.builder().authorId(paul.getId()).build()));
    }

    @Test
    void mapOnlyShowsActiveArtistsWithCoordinatesSortedByNameWithPublishedSheetCount() {
        List<PainterMapPoint> points = service.listPainters(null, null);

        assertThat(points).extracting(PainterMapPoint::getName).containsExactly("Marie Durand", "Paul Biya");
        assertThat(points.get(0).getPublishedSheets()).isEqualTo(2L);
        assertThat(points.get(0).getSpecialties()).containsExactly("Aquarelle", "Huile");
        assertThat(points.get(0).getLatitude()).isEqualTo(3.87);
        assertThat(points.get(1).getPublishedSheets()).isEqualTo(1L);
    }

    @Test
    void textFilterMatchesNameSlugOrCityIgnoringCase() {
        assertThat(service.listPainters("DOUALA", null)).extracting(PainterMapPoint::getSlug).containsExactly("paul");
        assertThat(service.listPainters("marie-d", null)).extracting(PainterMapPoint::getSlug).containsExactly("marie-durand");
        assertThat(service.listPainters("inconnu", null)).isEmpty();
    }

    @Test
    void specialtyFilterIsAnExactCaseInsensitiveMatch() {
        assertThat(service.listPainters(null, "huile")).extracting(PainterMapPoint::getSlug)
                .containsExactly("marie-durand");
        assertThat(service.listPainters(null, "Hui")).isEmpty();
    }

    @Test
    void specialtyListIsDeduplicatedSortedAndLimitedToActiveArtists() {
        assertThat(service.listSpecialties()).containsExactly("Aquarelle", "Fresque", "Huile");
    }

    private Artist artist(String name, String slug, String city, String status, Double lat, Double lng, String specialties) {
        Artist artist = new Artist();
        artist.setId(UUID.randomUUID());
        artist.setArtistName(name);
        artist.setSlug(slug);
        artist.setLocation(city);
        artist.setStatus(status);
        artist.setLatitude(lat);
        artist.setLongitude(lng);
        artist.setSpecialtyList(List.of(specialties.split("\\s*,\\s*")));
        return artist;
    }
}
