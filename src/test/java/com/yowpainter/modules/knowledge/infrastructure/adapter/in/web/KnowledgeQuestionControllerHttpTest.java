package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.application.service.KnowledgeQuestionService;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.QuestionStatus;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.QuestionResponse;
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
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KnowledgeQuestionController.class)
@Import({RestExceptionHandler.class, KnowledgeQuestionControllerHttpTest.MethodSecurityConfiguration.class})
class KnowledgeQuestionControllerHttpTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private final MockMvc mockMvc;

    @MockitoBean private KnowledgeQuestionService questionService;
    @MockitoBean private AuthenticatedUserResolver userResolver;
    @MockitoBean private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    private final Artist artist = mock(Artist.class);
    private final AppUser admin = AppUser.builder().id(UUID.randomUUID()).build();

    @Autowired
    KnowledgeQuestionControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @BeforeEach
    void resolveUsers() {
        when(userResolver.requireArtist(any(Authentication.class))).thenReturn(artist);
        when(userResolver.requireUser(any(Authentication.class))).thenReturn(admin);
    }

    @Test
    void anonymousVisitorCanAskAQuestion() throws Exception {
        when(questionService.ask(any())).thenReturn(QuestionResponse.builder().id(ID)
                .text("Comment diluer la gouache ?").authorName("Visiteur anonyme")
                .status(QuestionStatus.PENDING).build());

        mockMvc.perform(post("/api/public/knowledge/questions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Comment diluer la gouache ?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.authorName").value("Visiteur anonyme"));
    }

    @Test
    void recentQuestionsArePublicAndForwardTheLimit() throws Exception {
        when(questionService.listPublic(5)).thenReturn(List.of(QuestionResponse.builder().id(ID)
                .text("Comment diluer la gouache ?").status(QuestionStatus.ANSWERED).sheetSlug("gouache").build()));

        mockMvc.perform(get("/api/public/knowledge/questions").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sheetSlug").value("gouache"))
                .andExpect(jsonPath("$[0].status").value("ANSWERED"));
        mockMvc.perform(get("/api/public/knowledge/questions")).andExpect(status().isOk());

        verify(questionService).listPublic(5);
        verify(questionService).listPublic(20);
    }

    @Test
    void questionTextIsValidated() throws Exception {
        mockMvc.perform(post("/api/public/knowledge/questions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/public/knowledge/questions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/public/knowledge/questions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(questionService);
    }

    @Test
    void artistListsQuestionsAndLinksOneToTheirContent() throws Exception {
        var artistUser = user("artist").roles("ARTIST");
        when(questionService.list(QuestionStatus.PENDING)).thenReturn(List.of());

        mockMvc.perform(get("/api/knowledge/questions").with(artistUser).param("status", "PENDING"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mockMvc.perform(get("/api/knowledge/questions").with(artistUser)).andExpect(status().isOk());
        mockMvc.perform(post("/api/knowledge/questions/" + ID + "/link").with(artistUser)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sheetId\":\"" + ID + "\"}"))
                .andExpect(status().isOk());

        verify(questionService).list(QuestionStatus.PENDING);
        verify(questionService).list(null);
        verify(questionService).link(eq(artist), eq(ID), any());
    }

    @Test
    void linkingAnAlreadyAnsweredQuestionIsAConflict() throws Exception {
        when(questionService.link(eq(artist), eq(ID), any()))
                .thenThrow(new KnowledgeWorkflowException("Cette question a deja recu une reponse"));

        mockMvc.perform(post("/api/knowledge/questions/" + ID + "/link").with(user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sheetId\":\"" + ID + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void artistEndpointsRequireTheArtistRoleAndDeletionRequiresAdmin() throws Exception {
        mockMvc.perform(get("/api/knowledge/questions").with(user("buyer").roles("BUYER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/knowledge/questions/" + ID + "/link").with(user("buyer").roles("BUYER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/admin/knowledge/questions/" + ID).with(user("artist").roles("ARTIST")))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/admin/knowledge/questions/" + ID).with(user("admin").roles("ADMIN")))
                .andExpect(status().isNoContent());
        verify(questionService).delete(admin, ID);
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
