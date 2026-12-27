package com.yowpainter.modules.payment.application.service;

import com.yowpainter.config.KernelProperties;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.application.service.EmailService;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.event.application.service.EventService;
import com.yowpainter.modules.notification.application.service.NotificationService;
import com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto.PaymentResponse;
import com.yowpainter.modules.shop.application.service.InvoiceService;
import com.yowpainter.modules.shop.application.service.ShopService;
import com.yowpainter.modules.shop.domain.model.OrderStatus;
import com.yowpainter.modules.shop.domain.model.Payment;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import com.yowpainter.modules.shop.domain.port.out.OrderRepositoryPort;
import com.yowpainter.modules.shop.domain.port.out.PaymentRepositoryPort;
import com.yowpainter.modules.subscription.application.service.SubscriptionService;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.CheckoutItem;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.CreateRequest;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.CreatedResponse;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.SessionResponse;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.WebhookPayload;
import com.yowpainter.shared.kernel.adapter.dto.KernelPaymentOrderResponseDto;
import com.yowpainter.shared.kernel.port.KernelCheckoutSessionPort;
import com.yowpainter.shared.kernel.port.KernelPaymentOrderPort;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class PaymentServiceTest {

    @Mock private PaymentRepositoryPort paymentRepository;
    @Mock private AppUserRepositoryPort userRepository;
    @Mock private ShopService shopService;
    @Mock private EventService eventService;
    @Mock private WalletService walletService;
    @Mock private KernelCheckoutSessionPort kernelCheckoutSessionPort;
    @Mock private KernelPaymentOrderPort kernelPaymentOrderPort;
    @Mock private TenantTransactionExecutor tenantTransactionExecutor;
    @Mock private NotificationService notificationService;
    @Mock private ArtistRepositoryPort artistRepository;
    @Mock private EmailService emailService;
    @Mock private SubscriptionService subscriptionService;
    @Mock private InvoiceService invoiceService;
    @Mock private OrderRepositoryPort orderRepository;

    private PaymentService paymentService;

    private AppUser user;
    private Artist artist;
    private Payment orderPayment;
    private UUID organizationId;
    private UUID sessionId;

    private static final KernelProperties KERNEL_PROPERTIES = new KernelProperties(
            "https://kernel-core.yowyob.com/kernel-api", "yowpainter-client", "api-key", "tenant", null,
            "COMMERCE", "XAF", null, null, null, null, "yow-painter", false, null, null);

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(
                paymentRepository, userRepository, shopService, eventService, walletService,
                kernelCheckoutSessionPort, kernelPaymentOrderPort, tenantTransactionExecutor, KERNEL_PROPERTIES,
                notificationService, artistRepository, emailService, subscriptionService,
                invoiceService, orderRepository);
        ReflectionTestUtils.setField(paymentService, "backendUrl", "https://api.yowpainter.com");
        ReflectionTestUtils.setField(paymentService, "frontendUrl", "https://app.yowpainter.com");
        ReflectionTestUtils.setField(paymentService, "platformOrganizationId", "");

        when(tenantTransactionExecutor.execute(ArgumentMatchers.<Supplier<Object>>any()))
                .thenAnswer(inv -> ((Supplier<?>) inv.getArgument(0)).get());
        doAnswer(inv -> {
            ((Runnable) inv.getArgument(0)).run();
            return null;
        }).when(tenantTransactionExecutor).execute(ArgumentMatchers.<Runnable>any());

        organizationId = UUID.randomUUID();
        sessionId = UUID.randomUUID();

        user = AppUser.builder()
                .firstName("Marie").lastName("Dupont")
                .email("marie@example.com")
                .build();
        user.setId(UUID.randomUUID());

        artist = Artist.builder()
                .firstName("Jean").lastName("Artiste")
                .email("jean@example.com").slug("jean-studio")
                .organizationId(organizationId)
                .build();
        artist.setId(UUID.randomUUID());

        UUID refId = UUID.randomUUID();
        orderPayment = Payment.builder()
                .userId(user.getId())
                .referenceId(refId)
                .referenceType("ORDER")
                .amount(new BigDecimal("15000"))
                .currency("XAF")
                .status(PaymentStatus.PENDING)
                .checkoutSessionId(sessionId)
                .kernelOrderId(sessionId.toString())
                .idempotencyKey("yowpainter-order-" + refId)
                .provider("YOWYOB_PAYMENT")
                .method("WALLET")
                .tenantId("jean-studio")
                .build();
        orderPayment.setId(UUID.randomUUID());

        when(artistRepository.findByStatus("ACTIVE")).thenReturn(List.of(artist));
        when(artistRepository.findBySlug("jean-studio")).thenReturn(Optional.of(artist));
        when(userRepository.findByEmail("marie@example.com")).thenReturn(Optional.of(user));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private SessionResponse checkoutSession(UUID id, String status, BigDecimal amount, String currency, String ref, UUID merchantOrgId) {
        return new SessionResponse(
                id, status, merchantOrgId, null,
                List.of(new CheckoutItem("Tableau Abstrait", null, 1, amount)),
                amount, currency, ref,
                "https://app.yowpainter.com/payment/return",
                UUID.randomUUID(), Instant.now(), Instant.now().plusSeconds(1800), null);
    }

    private void stubSubscription() {
        var sub = mock(com.yowpainter.modules.subscription.domain.model.Subscription.class);
        var plan = mock(com.yowpainter.modules.subscription.domain.model.SubscriptionPlan.class);
        when(sub.isActive()).thenReturn(true);
        when(plan.getCommissionRate()).thenReturn(new BigDecimal("0.10"));
        when(sub.getPlan()).thenReturn(plan);
        when(subscriptionService.getSubscriptionForArtist(artist.getEmail())).thenReturn(sub);
    }

    // ─── initiatePayment (Caisse Yowyob) ─────────────────────────────────────

    @Test
    void initiatePayment_shouldCreateCheckoutSessionWithItemsAndPublicHttpsUrls() {
        UUID orderId = UUID.randomUUID();
        UUID createdSessionId = UUID.randomUUID();
        String expectedRef = "yowpainter-order-" + orderId;

        when(paymentRepository.findByReferenceId(orderId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.createSession(any(CreateRequest.class), isNull(), isNull()))
                .thenReturn(new CreatedResponse(
                        checkoutSession(createdSessionId, "OPEN", new BigDecimal("15000"), "XAF", expectedRef, organizationId),
                        "https://kernel-core.yowyob.com/pay/checkout/" + createdSessionId));

        List<CheckoutItem> items = List.of(
                new CheckoutItem("Tableau A", "Huile sur toile", 1, new BigDecimal("10000")),
                new CheckoutItem("Cadre Bois", null, 2, new BigDecimal("2500"))
        );

        PaymentInitiationResult result = paymentService.initiatePayment(
                orderId, "ORDER", new BigDecimal("15000"), "jean-studio",
                "marie@example.com", items, null, null);

        assertThat(result.checkoutSessionId()).isEqualTo(createdSessionId);
        assertThat(result.checkoutUrl()).isEqualTo("https://kernel-core.yowyob.com/pay/checkout/" + createdSessionId);
        assertThat(result.redirectUrl()).isEqualTo(result.checkoutUrl());
        assertThat(result.status()).isEqualTo("OPEN");

        ArgumentCaptor<CreateRequest> captor = ArgumentCaptor.forClass(CreateRequest.class);
        verify(kernelCheckoutSessionPort).createSession(captor.capture(), isNull(), isNull());
        CreateRequest sent = captor.getValue();
        assertThat(sent.merchantOrganizationId()).isEqualTo(organizationId);
        assertThat(sent.currency()).isEqualTo("XAF");
        assertThat(sent.reference()).isEqualTo(expectedRef);
        assertThat(sent.items()).hasSize(2);
        assertThat(sent.returnUrl()).isEqualTo("https://app.yowpainter.com/payment/return?ref=" + orderId + "&type=ORDER");
        assertThat(sent.webhookUrl()).isEqualTo("https://api.yowpainter.com/api/payment/webhook");
    }

    @Test
    void initiatePayment_withLocalhostUrls_shouldOmitReturnAndWebhookUrlsToAvoidCheckoutInvalid() {
        ReflectionTestUtils.setField(paymentService, "frontendUrl", "http://localhost:3000");
        ReflectionTestUtils.setField(paymentService, "backendUrl", "http://localhost:8090");

        UUID orderId = UUID.randomUUID();
        UUID createdSessionId = UUID.randomUUID();
        when(paymentRepository.findByReferenceId(orderId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.createSession(any(CreateRequest.class), isNull(), isNull()))
                .thenReturn(new CreatedResponse(
                        checkoutSession(createdSessionId, "OPEN", new BigDecimal("5000"), "XAF", "yowpainter-order-" + orderId, organizationId),
                        "https://kernel-core.yowyob.com/pay/checkout/" + createdSessionId));

        paymentService.initiatePayment(orderId, "ORDER", new BigDecimal("5000"), "jean-studio", "marie@example.com", null);

        ArgumentCaptor<CreateRequest> captor = ArgumentCaptor.forClass(CreateRequest.class);
        verify(kernelCheckoutSessionPort).createSession(captor.capture(), isNull(), isNull());
        assertThat(captor.getValue().returnUrl()).isNull();
        assertThat(captor.getValue().webhookUrl()).isNull();
    }

    @Test
    void initiatePayment_whenIdempotentSessionExpired_shouldRotateReferenceAndCreateFreshSession() {
        UUID orderId = orderPayment.getReferenceId();
        UUID expiredSessionId = UUID.randomUUID();
        UUID freshSessionId = UUID.randomUUID();

        when(paymentRepository.findByReferenceId(orderId)).thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.createSession(any(CreateRequest.class), isNull(), isNull()))
                .thenReturn(new CreatedResponse(
                        checkoutSession(expiredSessionId, "EXPIRED", new BigDecimal("15000"), "XAF", orderPayment.getIdempotencyKey(), organizationId),
                        "https://kernel-core.yowyob.com/pay/checkout/" + expiredSessionId))
                .thenReturn(new CreatedResponse(
                        checkoutSession(freshSessionId, "OPEN", new BigDecimal("15000"), "XAF", "rotated", organizationId),
                        "https://kernel-core.yowyob.com/pay/checkout/" + freshSessionId));

        PaymentInitiationResult result = paymentService.initiatePayment(
                orderId, "ORDER", new BigDecimal("15000"), "jean-studio", "marie@example.com", null);

        assertThat(result.checkoutSessionId()).isEqualTo(freshSessionId);
        assertThat(result.status()).isEqualTo("OPEN");

        ArgumentCaptor<CreateRequest> captor = ArgumentCaptor.forClass(CreateRequest.class);
        verify(kernelCheckoutSessionPort, times(2)).createSession(captor.capture(), isNull(), isNull());
        assertThat(captor.getAllValues().get(1).reference())
                .startsWith("yowpainter-order-" + orderId + "-")
                .isNotEqualTo(captor.getAllValues().get(0).reference());
    }

    @Test
    void initiatePayment_whenPreviousAttemptFailed_shouldRotateReference() {
        UUID orderId = orderPayment.getReferenceId();
        orderPayment.setStatus(PaymentStatus.FAILED);
        UUID freshSessionId = UUID.randomUUID();

        when(paymentRepository.findByReferenceId(orderId)).thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.createSession(any(CreateRequest.class), isNull(), isNull()))
                .thenReturn(new CreatedResponse(
                        checkoutSession(freshSessionId, "OPEN", new BigDecimal("15000"), "XAF", "rotated", organizationId),
                        "https://kernel-core.yowyob.com/pay/checkout/" + freshSessionId));

        paymentService.initiatePayment(orderId, "ORDER", new BigDecimal("15000"), "jean-studio", "marie@example.com", null);

        ArgumentCaptor<CreateRequest> captor = ArgumentCaptor.forClass(CreateRequest.class);
        verify(kernelCheckoutSessionPort).createSession(captor.capture(), isNull(), isNull());
        assertThat(captor.getValue().reference()).startsWith("yowpainter-order-" + orderId + "-");
    }

    @Test
    void initiatePayment_whenAlreadyPaid_shouldRefuse() {
        UUID orderId = UUID.randomUUID();
        orderPayment.setStatus(PaymentStatus.SUCCEEDED);
        when(paymentRepository.findByReferenceId(orderId)).thenReturn(Optional.of(orderPayment));

        assertThatThrownBy(() -> paymentService.initiatePayment(
                orderId, "ORDER", new BigDecimal("15000"), "jean-studio", "marie@example.com", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("deja ete regle");

        verify(kernelCheckoutSessionPort, never()).createSession(any(), any(), any());
    }

    @Test
    void initiatePayment_withInvalidAmount_shouldRefuse() {
        assertThatThrownBy(() -> paymentService.initiatePayment(
                UUID.randomUUID(), "ORDER", BigDecimal.ZERO, "jean-studio", "marie@example.com", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Montant de paiement invalide");

        verify(kernelCheckoutSessionPort, never()).createSession(any(), any(), any());
    }

    @Test
    void initiatePayment_forSubscriptionWithPlatformOrgConfigured_shouldCreditPlatformOrganization() {
        UUID platformOrgId = UUID.randomUUID();
        ReflectionTestUtils.setField(paymentService, "platformOrganizationId", platformOrgId.toString());

        UUID subRefId = UUID.randomUUID();
        UUID createdSessionId = UUID.randomUUID();
        when(paymentRepository.findByReferenceId(subRefId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.createSession(any(CreateRequest.class), isNull(), isNull()))
                .thenReturn(new CreatedResponse(
                        checkoutSession(createdSessionId, "OPEN", new BigDecimal("10000"), "XAF", "yowpainter-subscription-" + subRefId, platformOrgId),
                        "https://kernel-core.yowyob.com/pay/checkout/" + createdSessionId));

        paymentService.initiatePayment(
                subRefId, "SUBSCRIPTION", new BigDecimal("10000"), "jean-studio", "marie@example.com",
                List.of(new CheckoutItem("Abonnement PRO", null, 1, new BigDecimal("10000"))), null, null);

        ArgumentCaptor<CreateRequest> captor = ArgumentCaptor.forClass(CreateRequest.class);
        verify(kernelCheckoutSessionPort).createSession(captor.capture(), isNull(), isNull());
        assertThat(captor.getValue().merchantOrganizationId()).isEqualTo(platformOrgId);
    }

    // ─── Webhook & re-read verification (Section 4) ──────────────────────────

    @Test
    void handleCheckoutWebhook_whenKernelConfirmsPaidWithMatchingFields_shouldFulfillAndCreditWallet() {
        stubSubscription();
        when(paymentRepository.findByCheckoutSessionId(sessionId)).thenReturn(Optional.of(orderPayment));
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));
        when(orderRepository.findById(orderPayment.getReferenceId())).thenReturn(Optional.empty());
        when(kernelCheckoutSessionPort.getSession(sessionId, null, null))
                .thenReturn(checkoutSession(sessionId, "PAID", new BigDecimal("15000"), "XAF", orderPayment.getIdempotencyKey(), organizationId));

        PaymentStatus result = paymentService.handleCheckoutWebhook(new WebhookPayload(
                "checkout.session.paid", sessionId, "PAID", orderPayment.getIdempotencyKey(), Instant.now()));

        assertThat(result).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(orderPayment.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        verify(shopService).updateOrderStatus(orderPayment.getReferenceId(), OrderStatus.PAID);
        verify(walletService).creditWallet(eq(artist), any(BigDecimal.class), any(), any(), anyString());
    }

    @Test
    void handleCheckoutWebhook_whenSpoofedPaidButKernelStillOpen_shouldStayPendingAndNotDeliver() {
        when(paymentRepository.findByCheckoutSessionId(sessionId)).thenReturn(Optional.of(orderPayment));
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.getSession(sessionId, null, null))
                .thenReturn(checkoutSession(sessionId, "OPEN", new BigDecimal("15000"), "XAF", orderPayment.getIdempotencyKey(), organizationId));

        PaymentStatus result = paymentService.handleCheckoutWebhook(new WebhookPayload(
                "checkout.session.paid", sessionId, "PAID", orderPayment.getIdempotencyKey(), Instant.now()));

        assertThat(result).isEqualTo(PaymentStatus.PENDING);
        assertThat(orderPayment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        verify(shopService, never()).updateOrderStatus(any(), any());
        verify(walletService, never()).creditWallet(any(), any(), any(), any(), anyString());
    }

    @Test
    void handleCheckoutWebhook_whenAmountDiffers_shouldRejectAndNotDeliver() {
        when(paymentRepository.findByCheckoutSessionId(sessionId)).thenReturn(Optional.of(orderPayment));
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.getSession(sessionId, null, null))
                .thenReturn(checkoutSession(sessionId, "PAID", new BigDecimal("100"), "XAF", orderPayment.getIdempotencyKey(), organizationId));

        PaymentStatus result = paymentService.handleCheckoutWebhook(new WebhookPayload(
                "checkout.session.paid", sessionId, "PAID", orderPayment.getIdempotencyKey(), Instant.now()));

        assertThat(result).isEqualTo(PaymentStatus.FAILED);
        assertThat(orderPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        verify(shopService, never()).updateOrderStatus(any(), any());
        verify(walletService, never()).creditWallet(any(), any(), any(), any(), anyString());
    }

    @Test
    void handleCheckoutWebhook_whenMerchantOrganizationDiffers_shouldRejectAndNotDeliver() {
        UUID wrongMerchantOrgId = UUID.randomUUID();
        when(paymentRepository.findByCheckoutSessionId(sessionId)).thenReturn(Optional.of(orderPayment));
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.getSession(sessionId, null, null))
                .thenReturn(checkoutSession(sessionId, "PAID", new BigDecimal("15000"), "XAF", orderPayment.getIdempotencyKey(), wrongMerchantOrgId));

        PaymentStatus result = paymentService.handleCheckoutWebhook(new WebhookPayload(
                "checkout.session.paid", sessionId, "PAID", orderPayment.getIdempotencyKey(), Instant.now()));

        assertThat(result).isEqualTo(PaymentStatus.FAILED);
        verify(shopService, never()).updateOrderStatus(any(), any());
        verify(walletService, never()).creditWallet(any(), any(), any(), any(), anyString());
    }

    @Test
    void handleCheckoutWebhook_whenKernelReportsCancelled_shouldMarkPaymentFailed() {
        when(paymentRepository.findByCheckoutSessionId(sessionId)).thenReturn(Optional.of(orderPayment));
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));
        when(kernelCheckoutSessionPort.getSession(sessionId, null, null))
                .thenReturn(checkoutSession(sessionId, "CANCELLED", new BigDecimal("15000"), "XAF", orderPayment.getIdempotencyKey(), organizationId));

        PaymentStatus result = paymentService.handleCheckoutWebhook(new WebhookPayload(
                "checkout.session.cancelled", sessionId, "CANCELLED", orderPayment.getIdempotencyKey(), Instant.now()));

        assertThat(result).isEqualTo(PaymentStatus.FAILED);
        assertThat(orderPayment.getFailureReason()).isEqualTo("CANCELLED");
        verify(notificationService).createNotification(eq(user.getId()), anyString());
    }

    @Test
    void refreshAndProcessBySessionId_whenPaid_shouldConfirmOrder() {
        stubSubscription();
        when(paymentRepository.findByCheckoutSessionId(sessionId)).thenReturn(Optional.of(orderPayment));
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));
        when(orderRepository.findById(orderPayment.getReferenceId())).thenReturn(Optional.empty());
        when(kernelCheckoutSessionPort.getSession(sessionId, null, null))
                .thenReturn(checkoutSession(sessionId, "PAID", new BigDecimal("15000"), "XAF", orderPayment.getIdempotencyKey(), organizationId));

        PaymentStatus result = paymentService.refreshAndProcessBySessionId(sessionId, user.getId());

        assertThat(result).isEqualTo(PaymentStatus.SUCCEEDED);
        verify(shopService).updateOrderStatus(orderPayment.getReferenceId(), OrderStatus.PAID);
    }

    // ─── Legacy / direct processSuccessfulPayment & history ──────────────────

    @Test
    void processSuccessfulPayment_withLegacyOrder_shouldStillVerifyAndCreditWallet() {
        stubSubscription();
        orderPayment.setCheckoutSessionId(null);
        orderPayment.setKernelOrderId("legacy-order-001");
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));
        when(orderRepository.findById(orderPayment.getReferenceId())).thenReturn(Optional.empty());
        when(kernelPaymentOrderPort.refreshPayment("legacy-order-001", organizationId))
                .thenReturn(new KernelPaymentOrderResponseDto(
                        "legacy-order-001", "tenant", "yowpainter-client", "YOWPAINTER_ORDER",
                        new BigDecimal("15000"), "XAF", "MYCOOLPAY", "MOBILE_MONEY", "237690000001",
                        "SUCCESS", "psp-ref-001", null, Instant.now(), Instant.now()));

        paymentService.processSuccessfulPayment("psp-ref-001", orderPayment.getReferenceId().toString());

        assertThat(orderPayment.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        verify(shopService).updateOrderStatus(orderPayment.getReferenceId(), OrderStatus.PAID);
    }

    @Test
    void processSuccessfulPayment_whenAlreadySucceeded_shouldDoNothing() {
        orderPayment.setStatus(PaymentStatus.SUCCEEDED);
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));

        paymentService.processSuccessfulPayment("tx-1", orderPayment.getReferenceId().toString());

        verify(kernelCheckoutSessionPort, never()).getSession(any(), any(), any());
        verify(shopService, never()).updateOrderStatus(any(), any());
    }

    @Test
    void processFailedPayment_whenAlreadySucceeded_shouldDoNothing() {
        orderPayment.setStatus(PaymentStatus.SUCCEEDED);
        when(paymentRepository.findByReferenceId(orderPayment.getReferenceId())).thenReturn(Optional.of(orderPayment));

        paymentService.processFailedPayment("tx-1", orderPayment.getReferenceId().toString(), "CANCELLED");

        verify(paymentRepository, never()).save(any());
        verify(notificationService, never()).createNotification(any(), anyString());
    }

    @Test
    void getPaymentHistory_shouldReturnUserPaymentsWithCheckoutSessionFields() {
        orderPayment.setCreatedAt(java.time.LocalDateTime.now());
        orderPayment.setRedirectUrl("https://kernel-core.yowyob.com/pay/checkout/" + sessionId);
        when(paymentRepository.findByUserIdOrderByCreatedAtDesc(user.getId())).thenReturn(List.of(orderPayment));

        List<PaymentResponse> result = paymentService.getPaymentHistory("marie@example.com");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCheckoutSessionId()).isEqualTo(sessionId);
        assertThat(result.get(0).getCheckoutUrl()).isEqualTo("https://kernel-core.yowyob.com/pay/checkout/" + sessionId);
    }

    @Test
    void isPublicHttpsUrl_shouldValidateStrictly() {
        assertThat(PaymentService.isPublicHttpsUrl("https://app.yowpainter.com")).isTrue();
        assertThat(PaymentService.isPublicHttpsUrl("https://yowpainter-backend-lpbz.onrender.com")).isTrue();
        assertThat(PaymentService.isPublicHttpsUrl("http://localhost:3000")).isFalse();
        assertThat(PaymentService.isPublicHttpsUrl("https://localhost:3000")).isFalse();
        assertThat(PaymentService.isPublicHttpsUrl("https://127.0.0.1:8090")).isFalse();
        assertThat(PaymentService.isPublicHttpsUrl("https://192.168.1.10")).isFalse();
        assertThat(PaymentService.isPublicHttpsUrl("http://api.yowpainter.com")).isFalse();
        assertThat(PaymentService.isPublicHttpsUrl("https://backend.internal")).isFalse();
        assertThat(PaymentService.isPublicHttpsUrl("")).isFalse();
    }
}
