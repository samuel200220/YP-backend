package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.config.RestExceptionHandler;
import com.yowpainter.modules.knowledge.application.service.KnowledgeRoadmapService;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgePermissionException;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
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

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KnowledgeRoadmapController.class)
@Import({RestExceptionHandler.class, KnowledgeRoadmapControllerHttpTest.MethodSecurityConfiguration.class})
class KnowledgeRoadmapControllerHttpTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private final MockMvc mockMvc;

    @MockitoBean
    private KnowledgeRoadmapService roadmapService;

    @MockitoBean
    private AuthenticatedUserResolver userResolver;

    @MockitoBean
    private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    private final Artist artist = mock(Artist.class);

    @Autowired
    KnowledgeRoadmapControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @BeforeEach
    void resolveArtistForMockAuthentication() {
        when(userResolver.requireArtist(any(Authentication.class))).thenReturn(artist);
    }

    @Test
    void publicRoadmapSearchAndDetailsForwardFiltersAndViewPreference() throws Exception {
        mockMvc.perform(get("/api/public/knowledge/roadmaps")
                        .param("q", "foundations")
                        .param("category", "color")
                        .param("level", "INTERMEDIATE")
                        .param("authorId", ID.toString())
                        .param("sort", "title")
                        .param("page", "1")
                        .param("size", "8"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/knowledge/roadmaps/color-basics")
                        .param("countView", "false"))
                .andExpect(status().isOk());

        verify(roadmapService).searchPublished("foundations", "color",
                com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel.INTERMEDIATE,
                ID, "title", 1, 8);
        verify(roadmapService).getPublishedBySlug("color-basics", false);
    }

    @Test
    void artistCanUseEveryOwnedRoadmapMapping() throws Exception {
        var artistUser = user("artist").roles("ARTIST");
        String body = """
                {"title":"Color foundations","level":"BEGINNER","steps":[{"title":"Materials"}]}
                """;

        mockMvc.perform(get("/api/knowledge/roadmaps/me").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/knowledge/roadmaps/me").with(artistUser).param("status", "DRAFT"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/knowledge/roadmaps/me/" + ID).with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/roadmaps").with(artistUser)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/knowledge/roadmaps/" + ID).with(artistUser)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/roadmaps/" + ID + "/submit").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/roadmaps/" + ID + "/withdraw").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/roadmaps/" + ID + "/archive").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/roadmaps/" + ID + "/restore").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/knowledge/roadmaps/" + ID).with(artistUser))
                .andExpect(status().isNoContent());

        verify(roadmapService).listMine(artist, null);
        verify(roadmapService).listMine(artist, ContentStatus.DRAFT);
        verify(roadmapService).getMine(artist, ID);
        verify(roadmapService).create(eq(artist), any());
        verify(roadmapService).update(eq(artist), eq(ID), any());
        verify(roadmapService).submit(artist, ID);
        verify(roadmapService).withdraw(artist, ID);
        verify(roadmapService).archive(artist, ID);
        verify(roadmapService).restore(artist, ID);
        verify(roadmapService).delete(artist, ID);
    }

    @Test
    void roadmapEndpointsEnforceArtistRoleValidateStepsAndMapPermissionFailures() throws Exception {
        mockMvc.perform(get("/api/knowledge/roadmaps/me").with(user("buyer").roles("BUYER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/knowledge/roadmaps").with(user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Empty roadmap\",\"level\":\"BEGINNER\",\"steps\":[]}"))
                .andExpect(status().isBadRequest());

        when(roadmapService.submit(eq(artist), eq(ID)))
                .thenThrow(new KnowledgePermissionException("A roadmap must reference published sheets"));
        mockMvc.perform(post("/api/knowledge/roadmaps/" + ID + "/submit")
                        .with(user("artist").roles("ARTIST")))
                .andExpect(status().isForbidden());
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
