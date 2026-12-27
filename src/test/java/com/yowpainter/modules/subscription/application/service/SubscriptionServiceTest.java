package com.yowpainter.modules.subscription.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.payment.application.service.PaymentInitiationResult;
import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.subscription.domain.model.Subscription;
import com.yowpainter.modules.subscription.domain.model.SubscriptionPlan;
import com.yowpainter.modules.subscription.domain.port.out.SubscriptionRepositoryPort;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SubscriptionServiceTest {

    @Mock private SubscriptionRepositoryPort subscriptionRepository;
    @Mock private ArtistRepositoryPort artistRepository;
    @Mock private PaymentService paymentService;
    @Mock private TenantTransactionExecutor tenantTransactionExecutor;

    private SubscriptionService subscriptionService;
    private Artist artist;
    private Subscription subscription;

    @BeforeEach
    void setUp() {
        subscriptionService = new SubscriptionService(
                subscriptionRepository, artistRepository, paymentService, tenantTransactionExecutor);

        lenient().doAnswer(inv -> {
            ((Runnable) inv.getArgument(0)).run();
            return null;
        }).when(tenantTransactionExecutor).execute(any(Runnable.class));

        artist = Artist.builder()
                .email("jean@example.com")
                .slug("jean-studio")
                .organizationId(UUID.randomUUID())
                .build();
        artist.setId(UUID.randomUUID());

        subscription = Subscription.builder()
                .id(UUID.randomUUID())
                .artistId(artist.getId())
                .plan(SubscriptionPlan.FREE)
                .isActive(true)
                .build();

        lenient().when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void initiateSubscriptionUpgrade_shouldGenerateUniqueReferenceIdPerAttempt() {
        when(artistRepository.findByEmail("jean@example.com")).thenReturn(Optional.of(artist));
        when(subscriptionRepository.findByArtistId(artist.getId())).thenReturn(Optional.of(subscription));
        when(paymentService.initiatePayment(any(), eq("SUBSCRIPTION"), any(BigDecimal.class),
                eq("jean-studio"), eq("jean@example.com"), anyList(), isNull(), isNull()))
                .thenAnswer(inv -> new PaymentInitiationResult(
                        UUID.randomUUID(), inv.getArgument(0), UUID.randomUUID(), "session-1",
                        "OPEN", "https://kernel-core.yowyob.com/pay/checkout/session-1", "ref-1", null));

        PaymentInitiationResult res1 = subscriptionService.initiateSubscriptionUpgrade(
                "jean@example.com", SubscriptionPlan.PRO, "237690000001", null, null);
        PaymentInitiationResult res2 = subscriptionService.initiateSubscriptionUpgrade(
                "jean@example.com", SubscriptionPlan.ELITE, "237690000001", null, null);

        assertThat(res1.referenceId()).isNotNull();
        assertThat(res2.referenceId()).isNotNull();
        assertThat(res1.referenceId()).isNotEqualTo(res2.referenceId());
        assertThat(res1.referenceId()).isNotEqualTo(artist.getId());
        assertThat(subscription.getPendingPlan()).isEqualTo(SubscriptionPlan.ELITE);
        assertThat(subscription.getPendingReferenceId()).isEqualTo(res2.referenceId());
    }

    @Test
    void confirmUpgradeByReference_shouldActivatePendingPlanAndClearPendingFields() {
        UUID refId = UUID.randomUUID();
        subscription.setPendingPlan(SubscriptionPlan.PRO);
        subscription.setPendingReferenceId(refId);
        when(subscriptionRepository.findByPendingReferenceId(refId)).thenReturn(Optional.of(subscription));

        SubscriptionPlan activated = subscriptionService.confirmUpgradeByReference(refId, new BigDecimal("10000"));

        assertThat(activated).isEqualTo(SubscriptionPlan.PRO);
        assertThat(subscription.getPlan()).isEqualTo(SubscriptionPlan.PRO);
        assertThat(subscription.getPendingPlan()).isNull();
        assertThat(subscription.getPendingReferenceId()).isNull();
        assertThat(subscription.isActive()).isTrue();
    }

    @Test
    void initiateSubscriptionUpgrade_withFreePlan_shouldThrow() {
        assertThatThrownBy(() -> subscriptionService.initiateSubscriptionUpgrade(
                "jean@example.com", SubscriptionPlan.FREE, "237690000001", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(paymentService);
    }
}
