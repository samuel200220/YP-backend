package com.yowpainter.modules.payment.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.payment.domain.model.Wallet;
import com.yowpainter.modules.payment.domain.model.WalletTransactionType;
import com.yowpainter.shared.kernel.adapter.dto.KernelBillingWalletDtos.*;
import com.yowpainter.shared.kernel.port.KernelBillingWalletPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PayoutServiceTest {

    @Mock private WalletService walletService;
    @Mock private ArtistRepositoryPort artistRepository;
    @Mock private KernelBillingWalletPort kernelBillingWalletPort;

    @InjectMocks
    private PayoutService payoutService;

    private Artist artist;
    private Wallet wallet;
    private UUID orgId;
    private UUID kernelWalletId;

    @BeforeEach
    void setUp() {
        orgId = UUID.randomUUID();
        kernelWalletId = UUID.randomUUID();

        artist = Artist.builder()
                .email("jean@example.com")
                .artistName("Jean Studio")
                .organizationId(orgId)
                .payoutPhone("690000001")
                .payoutNetwork("ORANGE")
                .build();
        artist.setId(UUID.randomUUID());

        wallet = Wallet.builder()
                .id(UUID.randomUUID())
                .artist(artist)
                .balance(new BigDecimal("50000"))
                .currency("XAF")
                .kernelWalletId(kernelWalletId)
                .build();
    }

    @Test
    void executeWithdrawal_whenKernelUnavailable_shouldRefuseWithoutDebiting() {
        when(artistRepository.findByEmail("jean@example.com")).thenReturn(Optional.of(artist));
        when(walletService.getWalletForArtist(artist)).thenReturn(wallet);
        when(kernelBillingWalletPort.checkWithdrawalAvailability(orgId))
                .thenReturn(new WithdrawalAvailabilityResponse(false));

        assertThatThrownBy(() -> payoutService.executeWithdrawal(
                "jean@example.com", new BigDecimal("10000"), null, "MOBILE_MONEY", null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("indisponible");

        verify(walletService, never()).debitWallet(any(), any(), any(), any(), anyString(), any(), anyString());
        verify(kernelBillingWalletPort, never()).withdraw(any(), any(), any(), any());
    }

    @Test
    void executeWithdrawal_whenKernelAvailable_shouldWithdrawAndDebitWallet() {
        UUID kernelTxId = UUID.randomUUID();
        when(artistRepository.findByEmail("jean@example.com")).thenReturn(Optional.of(artist));
        when(walletService.getWalletForArtist(artist)).thenReturn(wallet);
        when(walletService.ensureKernelBillingWallet(eq(artist), any())).thenReturn(wallet);
        when(kernelBillingWalletPort.checkWithdrawalAvailability(orgId))
                .thenReturn(new WithdrawalAvailabilityResponse(true));
        when(kernelBillingWalletPort.requestWithdrawalChallenge(eq(kernelWalletId), any(), eq(orgId), any()))
                .thenReturn(new ChallengeResponse("chal-tok-1", 300L, "654321"));
        when(kernelBillingWalletPort.withdraw(eq(kernelWalletId), any(), eq(orgId), any()))
                .thenReturn(new TransactionResponse(kernelTxId, kernelWalletId, new BigDecimal("10000"), "WITHDRAWAL", "COMPLETED", "WD-REF-1", Instant.now()));

        String ref = payoutService.executeWithdrawal(
                "jean@example.com", new BigDecimal("10000"), null, "MOBILE_MONEY", null, null);

        assertThat(ref).isEqualTo("WD-REF-1");
        verify(walletService).debitWallet(
                eq(artist),
                eq(new BigDecimal("10000")),
                eq(WalletTransactionType.WITHDRAWAL),
                eq(kernelTxId),
                contains("237690000001"),
                eq(kernelTxId),
                eq("COMPLETED")
        );
    }

    @Test
    void executeWithdrawal_whenInsufficientBalance_shouldRefuseBeforeKernel() {
        when(artistRepository.findByEmail("jean@example.com")).thenReturn(Optional.of(artist));
        when(walletService.getWalletForArtist(artist)).thenReturn(wallet);

        assertThatThrownBy(() -> payoutService.executeWithdrawal(
                "jean@example.com", new BigDecimal("90000"), null, "MOBILE_MONEY", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Solde insuffisant");

        verifyNoInteractions(kernelBillingWalletPort);
    }
}
