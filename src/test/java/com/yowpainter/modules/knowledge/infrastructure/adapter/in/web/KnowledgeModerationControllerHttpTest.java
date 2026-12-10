package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.application.service.KnowledgeModerationService;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.BatchModerationRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.BatchModerationResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ModerationQueueResponse;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KnowledgeModerationController.class)
@Import({RestExceptionHandler.class, KnowledgeModerationControllerHttpTest.MethodSecurityConfiguration.class})
class KnowledgeModerationControllerHttpTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private final MockMvc mockMvc;

    @MockitoBean private KnowledgeModerationService moderationService;
    @MockitoBean private AuthenticatedUserResolver userResolver;
    @MockitoBean private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    private final AppUser admin = AppUser.builder().id(UUID.randomUUID()).email("admin@example.test").build();

    @Autowired
    KnowledgeModerationControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @BeforeEach
    void resolveAdmin() {
        when(userResolver.requireUser(any(Authentication.class))).thenReturn(admin);
    }

    @Test
    void adminReadsQueueAndListsWithOptionalStatus() throws Exception {
        when(moderationService.getQueue()).thenReturn(
                ModerationQueueResponse.builder().sheets(List.of()).roadmaps(List.of()).build());
        var adminUser = user("admin").roles("ADMIN");

        mockMvc.perform(get("/api/admin/knowledge/moderation/queue").with(adminUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sheets").isArray())
                .andExpect(jsonPath("$.roadmaps").isArray());
        mockMvc.perform(get("/api/admin/knowledge/moderation/sheets").with(adminUser)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/knowledge/moderation/sheets").with(adminUser).param("status", "REVIEW"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/knowledge/moderation/roadmaps").with(adminUser).param("status", "REJECTED"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/knowledge/moderation/sheets/" + ID).with(adminUser)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/knowledge/moderation/roadmaps/" + ID).with(adminUser)).andExpect(status().isOk());

        verify(moderationService).listSheets(null);
        verify(moderationService).listSheets(ContentStatus.REVIEW);
        verify(moderationService).listRoadmaps(ContentStatus.REJECTED);
        verify(moderationService).getSheet(ID);
        verify(moderationService).getRoadmap(ID);
    }

    @Test
    void adminApprovesRejectsAndDeletesPassingTheAuthenticatedAdmin() throws Exception {
        var adminUser = user("admin").roles("ADMIN");

        mockMvc.perform(post("/api/admin/knowledge/moderation/sheets/" + ID + "/approve").with(adminUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/knowledge/moderation/sheets/" + ID + "/reject").with(adminUser)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Sources manquantes\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/knowledge/moderation/roadmaps/" + ID + "/approve").with(adminUser))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/knowledge/moderation/roadmaps/" + ID + "/reject").with(adminUser))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/knowledge/moderation/sheets/" + ID).with(adminUser))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/admin/knowledge/moderation/roadmaps/" + ID).with(adminUser))
                .andExpect(status().isNoContent());

        verify(moderationService).approveSheet(admin, ID);
        verify(moderationService).rejectSheet(admin, ID, "Sources manquantes");
        verify(moderationService).approveRoadmap(admin, ID);
        verify(moderationService).rejectRoadmap(admin, ID, null);
        verify(moderationService).deleteSheet(admin, ID);
        verify(moderationService).deleteRoadmap(admin, ID);
    }

    @Test
    void batchReturnsProcessedAndFailedEntries() throws Exception {
        when(moderationService.moderateBatch(eq(admin), any(BatchModerationRequest.class))).thenReturn(
                BatchModerationResponse.builder().processed(List.of(ID))
                        .failed(List.of(BatchModerationResponse.Failure.builder().id(UUID.randomUUID())
                                .message("Fiche introuvable").build())).build());

        mockMvc.perform(post("/api/admin/knowledge/moderation/batch").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"SHEET\",\"action\":\"APPROVE\",\"ids\":[\"" + ID + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processed[0]").value(ID.toString()))
                .andExpect(jsonPath("$.failed[0].message").value("Fiche introuvable"));
    }

    @Test
    void batchRejectsInvalidPayloads() throws Exception {
        var adminUser = user("admin").roles("ADMIN");
        mockMvc.perform(post("/api/admin/knowledge/moderation/batch").with(adminUser)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/admin/knowledge/moderation/batch").with(adminUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"SHEET\",\"action\":\"APPROVE\",\"ids\":[]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/admin/knowledge/moderation/batch").with(adminUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"OTHER\",\"action\":\"APPROVE\",\"ids\":[\"" + ID + "\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void moderationIsReservedToAdmins() throws Exception {
        for (var role : List.of(user("artist").roles("ARTIST"), user("buyer").roles("BUYER"))) {
            mockMvc.perform(get("/api/admin/knowledge/moderation/queue").with(role)).andExpect(status().isForbidden());
            mockMvc.perform(post("/api/admin/knowledge/moderation/sheets/" + ID + "/approve").with(role))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/admin/knowledge/moderation/roadmaps/" + ID).with(role))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(moderationService);
    }

    @Test
    void workflowConflictsAndMissingContentAreMappedToHttpErrors() throws Exception {
        var adminUser = user("admin").roles("ADMIN");
        when(moderationService.approveSheet(admin, ID))
                .thenThrow(new KnowledgeWorkflowException("Une fiche au statut DRAFT ne peut pas etre approuvee"));
        when(moderationService.rejectRoadmap(admin, ID, null))
                .thenThrow(new IllegalArgumentException("Roadmap introuvable : " + ID));

        mockMvc.perform(post("/api/admin/knowledge/moderation/sheets/" + ID + "/approve").with(adminUser))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/admin/knowledge/moderation/roadmaps/" + ID + "/reject").with(adminUser))
                .andExpect(status().isNotFound());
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
