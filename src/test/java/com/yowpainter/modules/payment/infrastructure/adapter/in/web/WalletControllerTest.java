package com.yowpainter.modules.payment.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.payment.application.service.PayoutService;
import com.yowpainter.modules.payment.application.service.WalletService;
import com.yowpainter.modules.payment.domain.model.Wallet;
import com.yowpainter.modules.payment.domain.model.WalletTransaction;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
class WalletControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private WalletService walletService;
    @MockitoBean private PayoutService payoutService;
    @MockitoBean private ArtistRepositoryPort artistRepository;
    @MockitoBean private AuthenticatedUserResolver userResolver;

    @Test
    @WithMockUser(roles = "ARTIST")
    void artistCanReadWalletBalanceAndTransactions() throws Exception {
        Artist artist = Artist.builder().build();
        when(userResolver.requireArtist(any())).thenReturn(artist);
        when(walletService.getWalletForArtist(artist)).thenReturn(Wallet.builder()
                .balance(new BigDecimal("123.45")).currency("XAF").build());
        when(walletService.getTransactionHistory(artist.getId())).thenReturn(List.<WalletTransaction>of());

        mockMvc.perform(get("/api/wallet/balance")
                        .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(123.45)).andExpect(jsonPath("$.currency").value("XAF"));
        mockMvc.perform(get("/api/wallet/transactions")
                        .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        verify(walletService).getWalletForArtist(artist);
        verify(walletService).getTransactionHistory(artist.getId());
    }

    @Test
    @WithMockUser(roles = "ARTIST")
    void artistCanRequestPayoutAndSavePayoutSettings() throws Exception {
        Artist artist = Artist.builder().build();
        when(userResolver.requireEmail(any())).thenReturn("artist@example.com");
        when(userResolver.requireArtist(any())).thenReturn(artist);
        when(payoutService.executeWithdrawal("artist@example.com", new BigDecimal("50.00"),
                null, "MOBILE_MONEY", null, null)).thenReturn("payout-123");

        mockMvc.perform(post("/api/wallet/withdraw").with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .param("amount", "50.00"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.providerReference").value("payout-123"));
        mockMvc.perform(post("/api/wallet/withdraw").with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .param("amount", "not-a-number"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/wallet/settings/payout")
                        .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .param("phoneNumber", "237600000001").param("network", "MTN"))
                .andExpect(status().isOk());

        verify(payoutService).executeWithdrawal("artist@example.com", new BigDecimal("50.00"),
                null, "MOBILE_MONEY", null, null);
        verify(artistRepository).save(artist);
        org.assertj.core.api.Assertions.assertThat(artist.getPayoutPhone()).isEqualTo("237600000001");
        org.assertj.core.api.Assertions.assertThat(artist.getPayoutNetwork()).isEqualTo("MTN");
    }

    @Test
    @WithMockUser(roles = "BUYER")
    void walletEndpointsAreArtistOnly() throws Exception {
        mockMvc.perform(get("/api/wallet/balance")
                .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/wallet/transactions")
                .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/wallet/withdraw")
                .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))
                .param("amount", "20")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/wallet/settings/payout")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))
                        .param("phoneNumber", "237600000001").param("network", "MTN"))
                .andExpect(status().isForbidden());
    }

    @Test
    void walletEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/wallet/balance")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/wallet/transactions")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/wallet/withdraw").param("amount", "20")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/wallet/settings/payout").param("phoneNumber", "237600000001").param("network", "MTN"))
                .andExpect(status().isForbidden());
    }
}
