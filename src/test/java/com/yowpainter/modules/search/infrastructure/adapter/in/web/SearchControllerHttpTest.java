package com.yowpainter.modules.search.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.application.service.ArtistService;
import com.yowpainter.modules.artwork.application.service.ArtworkService;
import com.yowpainter.modules.event.application.service.EventService;
import com.yowpainter.modules.knowledge.application.service.KnowledgeSearchService;
import com.yowpainter.config.RestExceptionHandler;
import com.yowpainter.shared.security.KernelJwtAuthenticationConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchController.class)
@Import({RestExceptionHandler.class, SearchControllerHttpTest.TestSecurityConfiguration.class})
class SearchControllerHttpTest {

    private final MockMvc mockMvc;

    @MockitoBean
    private ArtistService artistService;

    @MockitoBean
    private ArtworkService artworkService;

    @MockitoBean
    private EventService eventService;

    @MockitoBean
    private KnowledgeSearchService knowledgeSearchService;

    @MockitoBean
    private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    SearchControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void globalSearchAggregatesAllThreeSearchDomains() throws Exception {
        when(artistService.searchArtists("blue")).thenReturn(List.of());
        when(artworkService.searchArtworks("blue")).thenReturn(List.of());
        when(eventService.searchEvents("blue")).thenReturn(List.of());
        when(knowledgeSearchService.searchSheets("blue", 10)).thenReturn(List.of());
        when(knowledgeSearchService.searchRoadmaps("blue", 10)).thenReturn(List.of());

        mockMvc.perform(get("/api/public/search/global").param("q", "blue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists").isArray())
                .andExpect(jsonPath("$.artworks").isArray())
                .andExpect(jsonPath("$.events").isArray())
                .andExpect(jsonPath("$.sheets").isArray())
                .andExpect(jsonPath("$.roadmaps").isArray());

        verify(artistService).searchArtists("blue");
        verify(artworkService).searchArtworks("blue");
        verify(eventService).searchEvents("blue");
        verify(knowledgeSearchService).searchSheets("blue", 10);
        verify(knowledgeSearchService).searchRoadmaps("blue", 10);
    }

    @Test
    void suggestionsReturnArtworkAutocompleteMatches() throws Exception {
        when(artworkService.getSuggestions("wat")).thenReturn(List.of("watercolor", "water"));

        mockMvc.perform(get("/api/public/search/suggestions").param("q", "wat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("watercolor"))
                .andExpect(jsonPath("$[1]").value("water"));

        verify(artworkService).getSuggestions("wat");
    }

    @Test
    void searchRequiresQueryParameter() throws Exception {
        mockMvc.perform(get("/api/public/search/global"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/public/search/suggestions"))
                .andExpect(status().isBadRequest());
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebSecurity
    static class TestSecurityConfiguration {
        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http.csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                    .build();
        }
    }
}
