package com.yowpainter.modules.admin.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.application.service.AuthService;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.AuthResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAuthControllerHttpTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AuthService authService;
    @MockitoBean AppUserRepositoryPort userRepository;
    @MockitoBean ArtistRepositoryPort artistRepository;

    @BeforeEach
    void setUp() {
        when(userRepository.findByEmail("admin@example.test")).thenReturn(Optional.of(
                AppUser.builder().id(UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"))
                        .email("admin@example.test").passwordHash("unused").role(UserRole.ROLE_ADMIN).build()));
    }

    @Test
    void adminLoginAndRegistrationExposeSuccessAndControlledFailures() throws Exception {
        when(authService.loginAdmin(any())).thenReturn(AuthResponse.builder().accessToken("admin-access").build());
        mockMvc.perform(post("/api/admin/auth/login").header("Authorization", "Bearer test-token-admin@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@example.test\",\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("admin-access"));
        mockMvc.perform(post("/api/admin/auth/login").header("Authorization", "Bearer test-token-admin@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"invalid\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());

        when(authService.registerAdmin(any())).thenReturn(AuthResponse.builder().email("new-admin@example.test").build());
        mockMvc.perform(post("/api/admin/auth/register").header("Authorization", "Bearer test-token-admin@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"New\",\"lastName\":\"Admin\",\"email\":\"new-admin@example.test\",\"password\":\"secret\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new-admin@example.test"));

        when(authService.registerAdmin(any())).thenThrow(new IllegalArgumentException("registration denied"));
        mockMvc.perform(post("/api/admin/auth/register").header("Authorization", "Bearer test-token-admin@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"New\",\"lastName\":\"Admin\",\"email\":\"new-admin@example.test\",\"password\":\"secret\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("registration denied"));
    }
}
