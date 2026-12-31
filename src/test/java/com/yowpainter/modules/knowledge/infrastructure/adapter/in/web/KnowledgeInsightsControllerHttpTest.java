package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.knowledge.application.service.KnowledgeArtistStatsService;
import com.yowpainter.modules.knowledge.application.service.KnowledgePainterMapService;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ArtistKnowledgeStatsResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PainterMapPoint;
import com.yowpainter.config.RestExceptionHandler;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import com.yowpainter.shared.security.KernelJwtAuthenticationConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KnowledgeInsightsController.class)
@Import({RestExceptionHandler.class, KnowledgeInsightsControllerHttpTest.MethodSecurityConfiguration.class})
class KnowledgeInsightsControllerHttpTest {

    private final MockMvc mockMvc;

    @MockitoBean private KnowledgeArtistStatsService statsService;
    @MockitoBean private KnowledgePainterMapService painterMapService;
    @MockitoBean private AuthenticatedUserResolver userResolver;
    @MockitoBean private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    private final Artist artist = mock(Artist.class);

    @Autowired
    KnowledgeInsightsControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @BeforeEach
    void resolveArtist() {
        when(userResolver.requireArtist(any(Authentication.class))).thenReturn(artist);
    }

    @Test
    void artistReadsTheirStats() throws Exception {
        when(statsService.getMyStats(artist)).thenReturn(ArtistKnowledgeStatsResponse.builder()
                .sheetsByStatus(Map.of(ContentStatus.PUBLISHED, 3L)).totalViews(1200).contributorScore(72).build());

        mockMvc.perform(get("/api/knowledge/stats/me").with(user("artist").roles("ARTIST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalViews").value(1200))
                .andExpect(jsonPath("$.contributorScore").value(72))
                .andExpect(jsonPath("$.sheetsByStatus.PUBLISHED").value(3));
    }

    @Test
    void statsAreReservedToArtists() throws Exception {
        mockMvc.perform(get("/api/knowledge/stats/me").with(user("buyer").roles("BUYER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void mapAndSpecialtiesArePublicAndForwardFilters() throws Exception {
        when(painterMapService.listPainters("douala", "Huile")).thenReturn(List.of(PainterMapPoint.builder()
                .slug("paul").name("Paul").latitude(4.05).longitude(9.7).specialties(List.of("Huile")).build()));
        when(painterMapService.listSpecialties()).thenReturn(List.of("Aquarelle", "Huile"));

        mockMvc.perform(get("/api/public/knowledge/painters").param("q", "douala").param("specialty", "Huile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("paul"))
                .andExpect(jsonPath("$[0].latitude").value(4.05));
        mockMvc.perform(get("/api/public/knowledge/specialties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1]").value("Huile"));

        verify(painterMapService).listPainters("douala", "Huile");
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableMethodSecurity
    @EnableWebSecurity
    static class MethodSecurityConfiguration {
        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http.csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                    .build();
        }
    }
}
