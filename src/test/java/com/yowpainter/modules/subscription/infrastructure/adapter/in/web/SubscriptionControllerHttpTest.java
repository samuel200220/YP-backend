package com.yowpainter.modules.subscription.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.payment.application.service.PaymentInitiationResult;
import com.yowpainter.modules.subscription.application.service.SubscriptionService;
import com.yowpainter.modules.subscription.domain.model.Subscription;
import com.yowpainter.modules.subscription.domain.model.SubscriptionPlan;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SubscriptionControllerHttpTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean SubscriptionService subscriptionService;
    @MockitoBean ArtistRepositoryPort artistRepository;
    @MockitoBean AppUserRepositoryPort userRepository;

    @BeforeEach
    void setUpSecurityUsers() {
        when(artistRepository.findByEmail("artist@example.test")).thenReturn(Optional.of(
                Artist.builder().id(UUID.fromString("44444444-4444-4444-4444-444444444444"))
                        .email("artist@example.test").passwordHash("unused").role(UserRole.ROLE_ARTIST)
                        .artistName("Artist").slug("artist").status("ACTIVE").build()));
        when(userRepository.findByEmail("buyer@example.test")).thenReturn(Optional.of(
                AppUser.builder().id(UUID.randomUUID()).email("buyer@example.test")
                        .passwordHash("unused").role(UserRole.ROLE_BUYER).build()));
    }

    @Test
    void plansArePublicAndArtistSubscriptionActionsReturnServiceResults() throws Exception {
        mockMvc.perform(get("/api/subscription/plans").header("Authorization", "Bearer test-token-artist@example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(3)))
                .andExpect(jsonPath("$[0].name").value("FREE"))
                .andExpect(jsonPath("$[1].currency").value("XAF"));

        when(subscriptionService.getSubscriptionForArtist("artist@example.test")).thenReturn(
                Subscription.builder().artistId(UUID.fromString("44444444-4444-4444-4444-444444444444"))
                        .plan(SubscriptionPlan.PRO).isActive(true).build());
        when(subscriptionService.initiateSubscriptionUpgrade(
                "artist@example.test", SubscriptionPlan.ELITE, "+237600000000", null, null))
                .thenReturn(new PaymentInitiationResult(UUID.fromString("55555555-5555-5555-5555-555555555555"),
                        "order-1", "PENDING", "https://pay.example.test/checkout"));

        mockMvc.perform(get("/api/subscription/my-plan").header("Authorization", "Bearer test-token-artist@example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan").value("PRO"))
                .andExpect(jsonPath("$.active").value(true));
        mockMvc.perform(post("/api/subscription/upgrade/checkout").header("Authorization", "Bearer test-token-artist@example.test")
                        .param("plan", "ELITE").param("phoneNumber", "+237600000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentReference").value("order-1"))
                .andExpect(jsonPath("$.redirectUrl").value("https://pay.example.test/checkout"));
        mockMvc.perform(delete("/api/subscription/cancel").header("Authorization", "Bearer test-token-artist@example.test"))
                .andExpect(status().isOk());
        verify(subscriptionService).cancelSubscription("artist@example.test");
    }

    @Test
    void subscriptionActionsRejectNonArtistRoles() throws Exception {
        mockMvc.perform(get("/api/subscription/my-plan").header("Authorization", "Bearer test-token-buyer@example.test"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/subscription/upgrade/checkout").header("Authorization", "Bearer test-token-buyer@example.test")
                        .param("plan", "PRO").param("phoneNumber", "123"))
                .andExpect(status().isForbidden());
    }

}
