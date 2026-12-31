package com.yowpainter.modules.auth.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.application.service.UserProfileImageService;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.ProfileImageUploadResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import java.util.UUID;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BuyerAndUserProfileControllerHttpTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AppUserRepositoryPort userRepository;
    @MockitoBean ArtistRepositoryPort artistRepository;
    @MockitoBean UserProfileImageService userProfileImageService;

    private final AppUser buyer = AppUser.builder()
            .id(UUID.fromString("11111111-1111-1111-1111-111111111111"))
            .firstName("Buyer").lastName("Example").email("buyer@example.test")
            .passwordHash("unused").role(UserRole.ROLE_BUYER).build();

    @BeforeEach
    void setUp() {
        when(userRepository.findByEmail("buyer@example.test")).thenReturn(Optional.of(buyer));
    }

    @Test
    void buyerProfileCanBeReadUpdatedAndSanitized() throws Exception {
        when(userRepository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(get("/api/buyer/me").header("Authorization", "Bearer test-token-buyer@example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("buyer@example.test"))
                .andExpect(jsonPath("$.role").value("ROLE_BUYER"));

        mockMvc.perform(put("/api/buyer/me").header("Authorization", "Bearer test-token-buyer@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Updated\",\"lastName\":\"Buyer\",\"bio\":\"Art fan\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.bio").value("Art fan"));
        mockMvc.perform(put("/api/buyer/me").header("Authorization", "Bearer test-token-buyer@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Buyer\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/buyer/me/profile-picture").header("Authorization", "Bearer test-token-buyer@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profilePictureUrl\":\"https://cdn.example.test/api/files/avatar.jpg?size=small\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePictureUrl").value("/api/files/avatar.jpg?size=small"));
        verify(userRepository, org.mockito.Mockito.times(2)).save(any(AppUser.class));
    }

    @Test
    void userProfileFileEndpointsForwardUserTokenAndDocumentType() throws Exception {
        when(userProfileImageService.uploadProfilePicture(any(), any(), any()))
                .thenReturn(ProfileImageUploadResponse.builder()
                        .fileId(UUID.fromString("88888888-8888-8888-8888-888888888888"))
                        .imageUrl("/files/profile.jpg").build());
        when(userProfileImageService.uploadFile(any(), any(), any(), any()))
                .thenReturn(ProfileImageUploadResponse.builder()
                        .fileId(UUID.fromString("99999999-9999-9999-9999-999999999999"))
                        .imageUrl("/files/poster.png").build());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/me/profile-picture")
                        .file(new MockMultipartFile("file", "profile.jpg", "image/jpeg", new byte[]{1}))
                        .header("Authorization", "Bearer test-token-buyer@example.test"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileId").value("88888888-8888-8888-8888-888888888888"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/me/files/upload")
                        .file(new MockMultipartFile("file", "poster.png", "image/png", new byte[]{2}))
                        .param("documentType", "EVENT_POSTER")
                        .header("Authorization", "Bearer test-token-buyer@example.test"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileId").value("99999999-9999-9999-9999-999999999999"));
        verify(userProfileImageService).uploadFile(eq(buyer), any(),
                eq("test-token-buyer@example.test"), eq("EVENT_POSTER"));
    }
}
