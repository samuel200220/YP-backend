package com.yowpainter.modules.artist.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.application.service.ArtistService;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ArtistAnalyticsResponse;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ArtistResponse;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ArtistControllerHttpTest {

    private static final UUID ARTIST_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Autowired MockMvc mockMvc;
    @MockitoBean ArtistService artistService;
    @MockitoBean ArtistRepositoryPort artistRepository;
    @MockitoBean AppUserRepositoryPort userRepository;

    @BeforeEach
    void setUpSecurityUser() {
        when(artistRepository.findByEmail("artist@example.test")).thenReturn(Optional.of(artist()));
    }

    @Test
    void publicArtistMappingsReturnProfileSearchResultsAndIdLookup() throws Exception {
        ArtistResponse response = ArtistResponse.builder().id(ARTIST_ID).artistName("Blue Studio")
                .slug("blue-studio").status("ACTIVE").build();
        when(artistService.getArtistBySlug("blue-studio")).thenReturn(response);
        when(artistService.searchArtists("blue")).thenReturn(List.of(response));
        when(artistService.getArtistById(ARTIST_ID)).thenReturn(response);

        mockMvc.perform(get("/api/public/artists/blue-studio"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.slug").value("blue-studio"));
        mockMvc.perform(get("/api/public/artists/search").param("q", "blue"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].artistName").value("Blue Studio"));
        mockMvc.perform(get("/api/public/artists/id/" + ARTIST_ID))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(ARTIST_ID.toString()));
    }

    @Test
    void artistDashboardMappingsRequireArtistRoleAndValidateUpdates() throws Exception {
        ArtistResponse response = ArtistResponse.builder().id(ARTIST_ID).artistName("Blue Studio").build();
        when(artistService.getMyProfileWithSync(any(Artist.class), anyString())).thenReturn(response);
        when(artistService.updateArtist(eq("artist@example.test"), any())).thenReturn(response);
        when(artistService.getArtistAnalytics("artist@example.test")).thenReturn(
                ArtistAnalyticsResponse.builder().totalArtworks(5).publishedArtworks(3).totalLikes(7).build());

        mockMvc.perform(get("/api/artist/me").header("Authorization", "Bearer test-token-artist@example.test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.artistName").value("Blue Studio"));
        mockMvc.perform(put("/api/artist/me").header("Authorization", "Bearer test-token-artist@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"A\",\"lastName\":\"Artist\",\"artistName\":\"New Studio\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/artist/me").header("Authorization", "Bearer test-token-artist@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"artistName\":\" \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/artist/me/analytics").header("Authorization", "Bearer test-token-artist@example.test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalArtworks").value(5));

        AppUser buyer = AppUser.builder().id(UUID.randomUUID()).email("buyer@example.test")
                .passwordHash("unused").role(UserRole.ROLE_BUYER).build();
        when(userRepository.findByEmail("buyer@example.test")).thenReturn(Optional.of(buyer));
        mockMvc.perform(get("/api/artist/me").header("Authorization", "Bearer test-token-buyer@example.test"))
                .andExpect(status().isForbidden());
    }

    private static Artist artist() {
        return Artist.builder().id(ARTIST_ID).email("artist@example.test").passwordHash("unused")
                .role(UserRole.ROLE_ARTIST).artistName("Blue Studio").slug("blue-studio").status("ACTIVE").build();
    }

}
