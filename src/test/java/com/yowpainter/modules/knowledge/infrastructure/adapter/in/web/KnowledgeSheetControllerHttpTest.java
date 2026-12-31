package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.config.RestExceptionHandler;
import com.yowpainter.modules.knowledge.application.service.KnowledgeSheetService;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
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

@WebMvcTest(KnowledgeSheetController.class)
@Import({RestExceptionHandler.class, KnowledgeSheetControllerHttpTest.MethodSecurityConfiguration.class})
class KnowledgeSheetControllerHttpTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final UUID CATEGORY_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174001");

    private final MockMvc mockMvc;

    @MockitoBean
    private KnowledgeSheetService sheetService;

    @MockitoBean
    private AuthenticatedUserResolver userResolver;

    @MockitoBean
    private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    private final Artist artist = mock(Artist.class);

    @Autowired
    KnowledgeSheetControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @BeforeEach
    void resolveArtistForMockAuthentication() {
        when(userResolver.requireArtist(any(Authentication.class))).thenReturn(artist);
    }

    @Test
    void publicSheetSearchAndDetailsForwardFiltersAndViewPreference() throws Exception {
        mockMvc.perform(get("/api/public/knowledge/sheets")
                        .param("q", "pigment")
                        .param("category", "color")
                        .param("level", "BEGINNER")
                        .param("tag", "watercolor")
                        .param("authorId", ID.toString())
                        .param("sort", "popular")
                        .param("page", "2")
                        .param("size", "5"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/knowledge/sheets/layering").param("countView", "false"))
                .andExpect(status().isOk());

        verify(sheetService).searchPublished("pigment", "color",
                com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel.BEGINNER,
                "watercolor", ID, "popular", 2, 5);
        verify(sheetService).getPublishedBySlug("layering", false);
    }

    @Test
    void artistCanUseEveryOwnedSheetMapping() throws Exception {
        var artistUser = user("artist").roles("ARTIST");
        String body = """
                {"title":"Color theory","question":"How do pigments mix?","level":"BEGINNER","categoryId":"%s"}
                """.formatted(CATEGORY_ID);

        mockMvc.perform(get("/api/knowledge/sheets/me").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/knowledge/sheets/me").with(artistUser).param("status", "DRAFT"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/knowledge/sheets/me/" + ID).with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/sheets").with(artistUser)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/knowledge/sheets/" + ID).with(artistUser)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/sheets/" + ID + "/submit").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/sheets/" + ID + "/withdraw").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/sheets/" + ID + "/archive").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/sheets/" + ID + "/restore").with(artistUser))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/knowledge/sheets/" + ID).with(artistUser))
                .andExpect(status().isNoContent());

        verify(sheetService).listMine(artist, null);
        verify(sheetService).listMine(artist, ContentStatus.DRAFT);
        verify(sheetService).getMine(artist, ID);
        verify(sheetService).create(eq(artist), any());
        verify(sheetService).update(eq(artist), eq(ID), any());
        verify(sheetService).submit(artist, ID);
        verify(sheetService).withdraw(artist, ID);
        verify(sheetService).archive(artist, ID);
        verify(sheetService).restore(artist, ID);
        verify(sheetService).delete(artist, ID);
    }

    @Test
    void sheetEndpointsEnforceArtistRoleValidateInputsAndMapWorkflowConflicts() throws Exception {
        mockMvc.perform(get("/api/knowledge/sheets/me").with(user("buyer").roles("BUYER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/knowledge/sheets").with(user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/knowledge/sheets/me").with(user("artist").roles("ARTIST"))
                        .param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest());

        when(sheetService.submit(eq(artist), eq(ID)))
                .thenThrow(new KnowledgeWorkflowException("A published sheet cannot be submitted"));
        mockMvc.perform(post("/api/knowledge/sheets/" + ID + "/submit")
                        .with(user("artist").roles("ARTIST")))
                .andExpect(status().isConflict());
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
