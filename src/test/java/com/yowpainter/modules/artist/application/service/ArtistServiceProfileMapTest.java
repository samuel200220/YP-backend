package com.yowpainter.modules.artist.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ArtistResponse;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ArtistUpdateRequest;
import com.yowpainter.modules.artwork.domain.port.out.ArtworkLikeRepositoryPort;
import com.yowpainter.modules.artwork.domain.port.out.ArtworkRepositoryPort;
import com.yowpainter.modules.event.domain.port.out.EventRepositoryPort;
import com.yowpainter.modules.shop.domain.port.out.OrderRepositoryPort;
import com.yowpainter.modules.auth.application.port.out.KernelAuthPort;
import com.yowpainter.shared.tenant.TenantMigrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/** Specialites et coordonnees de la carte des peintres. */
@ExtendWith(MockitoExtension.class)
class ArtistServiceProfileMapTest {

    @Mock private ArtistRepositoryPort artistRepository;
    @Mock private ArtworkRepositoryPort artworkRepository;
    @Mock private ArtworkLikeRepositoryPort artworkLikeRepository;
    @Mock private OrderRepositoryPort orderRepository;
    @Mock private EventRepositoryPort eventRepository;
    @Mock private KernelAuthPort kernelAuthPort;
    @Mock private TenantMigrationService tenantMigrationService;
    @InjectMocks private ArtistService service;

    private Artist artist;

    @BeforeEach
    void setUp() {
        artist = new Artist();
        artist.setId(UUID.randomUUID());
        artist.setEmail("marie@example.test");
        artist.setArtistName("Marie Durand");
        artist.setSlug("marie-durand");
        lenient().when(artistRepository.findByEmail("marie@example.test")).thenReturn(Optional.of(artist));
        lenient().when(artistRepository.save(any(Artist.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void updateStoresSpecialtiesAndCoordinatesAndExposesThemInTheProfile() {
        ArtistUpdateRequest request = request();
        request.setSpecialties(List.of(" Aquarelle ", "Huile, sur toile", "aquarelle-dup", ""));
        request.setLatitude(3.87);
        request.setLongitude(11.52);

        ArtistResponse response = service.updateArtist("marie@example.test", request);

        assertThat(response.getSpecialties()).containsExactly("Aquarelle", "Huile  sur toile", "aquarelle-dup");
        assertThat(response.getLatitude()).isEqualTo(3.87);
        assertThat(response.getLongitude()).isEqualTo(11.52);
    }

    @Test
    void omittedSpecialtiesAndCoordinatesAreLeftUntouched() {
        artist.setSpecialtyList(List.of("Fresque"));
        artist.setLatitude(1.0);
        artist.setLongitude(2.0);

        ArtistResponse response = service.updateArtist("marie@example.test", request());

        assertThat(response.getSpecialties()).containsExactly("Fresque");
        assertThat(response.getLatitude()).isEqualTo(1.0);
        assertThat(response.getLongitude()).isEqualTo(2.0);
    }

    @Test
    void emptySpecialtyListClearsThem() {
        artist.setSpecialtyList(List.of("Fresque"));
        ArtistUpdateRequest request = request();
        request.setSpecialties(List.of());

        assertThat(service.updateArtist("marie@example.test", request).getSpecialties()).isEmpty();
    }

    @Test
    void latitudeAndLongitudeMustBeProvidedTogether() {
        ArtistUpdateRequest request = request();
        request.setLatitude(3.87);

        assertThatThrownBy(() -> service.updateArtist("marie@example.test", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ensemble");
    }

    @Test
    void searchFindsPaintersBySpecialtyAndToleratesMissingNames() {
        Artist watercolor = new Artist();
        watercolor.setId(UUID.randomUUID());
        watercolor.setArtistName("Paul");
        watercolor.setSlug("paul");
        watercolor.setSpecialtyList(List.of("Aquarelle"));
        Artist incomplete = new Artist();
        incomplete.setId(UUID.randomUUID());
        when(artistRepository.findAll()).thenReturn(List.of(artist, watercolor, incomplete));

        assertThat(service.searchArtists("aquarel")).extracting(ArtistResponse::getSlug).containsExactly("paul");
        assertThat(service.searchArtists("durand")).extracting(ArtistResponse::getSlug).containsExactly("marie-durand");
    }

    private ArtistUpdateRequest request() {
        ArtistUpdateRequest request = new ArtistUpdateRequest();
        request.setArtistName("Marie Durand");
        return request;
    }
}
