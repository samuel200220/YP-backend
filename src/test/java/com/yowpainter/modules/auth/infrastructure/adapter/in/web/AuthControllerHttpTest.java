package com.yowpainter.modules.auth.infrastructure.adapter.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowpainter.modules.auth.application.service.AuthService;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.AuthResponse;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.ProfileImageUploadResponse;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerHttpTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean AuthService authService;

    @Test
    void rolesAndRegistrationAvatarReturnExpectedResponses() throws Exception {
        when(authService.getAvailableRoles()).thenReturn(java.util.List.of("ROLE_ARTIST", "ROLE_BUYER"));
        when(authService.uploadRegistrationAvatar(any())).thenReturn(
                ProfileImageUploadResponse.builder()
                        .fileId(java.util.UUID.fromString("77777777-7777-7777-7777-777777777777"))
                        .imageUrl("/files/avatar.jpg").build());

        mockMvc.perform(get("/api/auth/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("ROLE_ARTIST"))
                .andExpect(jsonPath("$[1]").value("ROLE_BUYER"));
        mockMvc.perform(multipart("/api/auth/register/avatar")
                        .file(new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[]{1, 2})))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileId").value("77777777-7777-7777-7777-777777777777"));
    }

    @Test
    void registrationValidatesInputAndRejectsPublicAdminRole() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Doe\",\"email\":\"bad\",\"password\":\"secret\",\"role\":\"ROLE_BUYER\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Admin\",\"lastName\":\"User\",\"email\":\"admin@example.test\",\"password\":\"Secret123!\",\"role\":\"ROLE_ADMIN\"}"))
                .andExpect(status().isBadRequest());

        RegisterRequest request = RegisterRequest.builder().firstName("Buyer").lastName("One")
                .email("buyer@example.test").password("Secret123!").role(UserRole.ROLE_BUYER).build();
        when(authService.register(any())).thenReturn(AuthResponse.builder().email(request.getEmail()).build());
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("buyer@example.test"));
    }

    @Test
    void registrationReportsAnUnreachableKernelAsServiceUnavailableWithAReadableMessage() throws Exception {
        RegisterRequest request = RegisterRequest.builder().firstName("Buyer").lastName("One")
                .email("buyer@example.test").password("Secret123!").role(UserRole.ROLE_BUYER).build();
        when(authService.register(any())).thenThrow(new org.springframework.web.client.ResourceAccessException(
                "I/O error on GET request for \"http://localhost:8080/api/auth/discover-sign-up-contexts\": Connection refused"));

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Kernel")));
    }

    @Test
    void loginRefreshAndLogoutHandleSuccessfulAndRejectedTokens() throws Exception {
        when(authService.login(any())).thenReturn(AuthResponse.builder().accessToken("access").build());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"person@example.test\",\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());

        when(authService.refreshToken("refresh-ok")).thenReturn(AuthResponse.builder().accessToken("new-access").build());
        mockMvc.perform(post("/api/auth/refresh").param("refreshToken", "refresh-ok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access"));
        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("refreshToken est requis"));

        mockMvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"refresh-ok\"}"))
                .andExpect(status().isOk());
        verify(authService).logoutWithRefreshToken("refresh-ok");
    }

    @Test
    void passwordAndEmailRecoveryEndpointsValidateAndReturnTheirDocumentedOutcomes() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"invalid\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"person@example.test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Si un compte existe")));

        mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"token\",\"newPassword\":\"short\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"token\",\"newPassword\":\"long-enough-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("réinitialisé")));

        mockMvc.perform(post("/api/auth/confirm-email").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"\"}"))
                .andExpect(status().isBadRequest());
        when(authService.confirmEmail("verify-token")).thenReturn(AuthResponse.builder().message("verified").build());
        mockMvc.perform(post("/api/auth/confirm-email").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"verify-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("verified"));
        mockMvc.perform(get("/api/auth/confirm-email").param("verificationToken", "verify-token"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("/register/verify?success=true")));
    }
}
