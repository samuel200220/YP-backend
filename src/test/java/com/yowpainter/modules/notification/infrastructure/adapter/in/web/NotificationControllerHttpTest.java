package com.yowpainter.modules.notification.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.notification.application.service.NotificationService;
import com.yowpainter.modules.notification.domain.model.Notification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationControllerHttpTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean NotificationService notificationService;
    @MockitoBean ArtistRepositoryPort artistRepository;
    @MockitoBean AppUserRepositoryPort userRepository;

    @BeforeEach
    void setUpSecurityUser() {
        when(userRepository.findByEmail("reader@example.test")).thenReturn(Optional.of(
                AppUser.builder().id(UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"))
                        .email("reader@example.test").passwordHash("unused").role(UserRole.ROLE_BUYER).build()));
    }

    @Test
    void notificationMappingsListAndUpdateTheAuthenticatedUsersNotifications() throws Exception {
        UUID notificationId = UUID.fromString("66666666-6666-6666-6666-666666666666");
        AppUser user = AppUser.builder().id(UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc")).email("reader@example.test")
                .passwordHash("unused").role(UserRole.ROLE_BUYER).build();
        when(notificationService.getNotificationsForUser("reader@example.test")).thenReturn(List.of(
                Notification.builder().id(notificationId).userId(user.getId()).message("New artwork").build()));

        mockMvc.perform(get("/api/notifications").header("Authorization", "Bearer test-token-reader@example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(notificationId.toString()))
                .andExpect(jsonPath("$[0].message").value("New artwork"))
                .andExpect(jsonPath("$[0].read").value(false));
        mockMvc.perform(patch("/api/notifications/" + notificationId + "/read")
                        .header("Authorization", "Bearer test-token-reader@example.test"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/notifications/mark-all-read")
                        .header("Authorization", "Bearer test-token-reader@example.test"))
                .andExpect(status().isOk());

        verify(notificationService).markAsRead(notificationId);
        verify(notificationService).markAllAsRead("reader@example.test");
    }
}
