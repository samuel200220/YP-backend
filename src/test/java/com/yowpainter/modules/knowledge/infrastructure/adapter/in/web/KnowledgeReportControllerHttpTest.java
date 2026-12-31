package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.application.service.KnowledgeReportService;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.ReportStatus;
import com.yowpainter.modules.knowledge.domain.model.ReportTargetType;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ReportResponse;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KnowledgeReportController.class)
@Import({RestExceptionHandler.class, KnowledgeReportControllerHttpTest.MethodSecurityConfiguration.class})
class KnowledgeReportControllerHttpTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private final MockMvc mockMvc;

    @MockitoBean private KnowledgeReportService reportService;
    @MockitoBean private AuthenticatedUserResolver userResolver;
    @MockitoBean private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    private final AppUser admin = AppUser.builder().id(UUID.randomUUID()).build();

    @Autowired
    KnowledgeReportControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @BeforeEach
    void resolveAdmin() {
        when(userResolver.requireUser(any(Authentication.class))).thenReturn(admin);
    }

    @Test
    void anonymousVisitorCanReportContent() throws Exception {
        when(reportService.submit(any())).thenReturn(ReportResponse.builder().id(ID)
                .targetType(ReportTargetType.SHEET).targetId(ID).targetLabel("Glacis")
                .status(ReportStatus.OPEN).build());

        mockMvc.perform(post("/api/public/knowledge/reports").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"SHEET\",\"targetId\":\"" + ID + "\",\"reason\":\"Contenu inexact\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.targetLabel").value("Glacis"));
    }

    @Test
    void reportPayloadIsValidatedAndMissingTargetsAreNotFound() throws Exception {
        mockMvc.perform(post("/api/public/knowledge/reports").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/public/knowledge/reports").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"SHEET\",\"targetId\":\"" + ID + "\",\"reason\":\"  \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/public/knowledge/reports").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"NOPE\",\"targetId\":\"" + ID + "\",\"reason\":\"x\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(reportService);

        when(reportService.submit(any())).thenThrow(new IllegalArgumentException("Fiche introuvable : " + ID));
        mockMvc.perform(post("/api/public/knowledge/reports").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"SHEET\",\"targetId\":\"" + ID + "\",\"reason\":\"x\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminListsFiltersAndClosesReports() throws Exception {
        var adminUser = user("admin").roles("ADMIN");
        when(reportService.list(ReportStatus.OPEN, 1, 5)).thenReturn(PageResponse.<ReportResponse>builder()
                .content(List.of()).page(1).size(5).totalElements(0).totalPages(0).build());

        mockMvc.perform(get("/api/admin/knowledge/reports").with(adminUser)
                        .param("status", "OPEN").param("page", "1").param("size", "5"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        mockMvc.perform(post("/api/admin/knowledge/reports/" + ID + "/resolve").with(adminUser)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Fiche supprimee\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/knowledge/reports/" + ID + "/dismiss").with(adminUser))
                .andExpect(status().isOk());

        verify(reportService).list(ReportStatus.OPEN, 1, 5);
        verify(reportService).resolve(admin, ID, "Fiche supprimee");
        verify(reportService).dismiss(admin, ID, null);
    }

    @Test
    void closingAnAlreadyClosedReportIsAConflict() throws Exception {
        when(reportService.resolve(admin, ID, null))
                .thenThrow(new KnowledgeWorkflowException("Ce signalement est deja clos"));

        mockMvc.perform(post("/api/admin/knowledge/reports/" + ID + "/resolve").with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict());
    }

    @Test
    void adminReportEndpointsAreForbiddenToOtherRoles() throws Exception {
        for (var role : List.of(user("artist").roles("ARTIST"), user("buyer").roles("BUYER"))) {
            mockMvc.perform(get("/api/admin/knowledge/reports").with(role)).andExpect(status().isForbidden());
            mockMvc.perform(post("/api/admin/knowledge/reports/" + ID + "/resolve").with(role))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/admin/knowledge/reports/" + ID + "/dismiss").with(role))
                    .andExpect(status().isForbidden());
        }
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
