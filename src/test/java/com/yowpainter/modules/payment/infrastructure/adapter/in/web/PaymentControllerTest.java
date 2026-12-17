package com.yowpainter.modules.payment.infrastructure.adapter.in.web;

import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto.PaymentResponse;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.WebhookPayload;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock private PaymentService paymentService;
    @Mock private AuthenticatedUserResolver authenticatedUserResolver;
    @Mock private Authentication authentication;

    private PaymentController controller;

    @BeforeEach
    void setUp() {
        controller = new PaymentController(paymentService, authenticatedUserResolver);
    }

    @Test
    void handleCheckoutWebhook_shouldDelegateToPaymentServiceAndReturnStatus() {
        UUID sessionId = UUID.randomUUID();
        WebhookPayload payload = new WebhookPayload(
                "checkout.session.paid", sessionId, "PAID", "yowpainter-order-123", Instant.now());
        when(paymentService.handleCheckoutWebhook(payload)).thenReturn(PaymentStatus.SUCCEEDED);

        ResponseEntity<Map<String, String>> response = controller.handleCheckoutWebhook(payload);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).containsEntry("received", "true").containsEntry("status", "SUCCEEDED");
        verify(paymentService).handleCheckoutWebhook(payload);
    }

    @Test
    void handlePaymentCallback_withCheckoutSessionFormat_shouldRouteToCheckoutWebhook() {
        UUID sessionId = UUID.randomUUID();
        Map<String, Object> body = Map.of(
                "event", "checkout.session.cancelled",
                "sessionId", sessionId.toString(),
                "status", "CANCELLED",
                "reference", "yowpainter-order-456"
        );

        ResponseEntity<String> response = controller.handlePaymentCallback(body);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        ArgumentCaptor<WebhookPayload> captor = ArgumentCaptor.forClass(WebhookPayload.class);
        verify(paymentService).handleCheckoutWebhook(captor.capture());
        assertThat(captor.getValue().sessionId()).isEqualTo(sessionId);
        assertThat(captor.getValue().event()).isEqualTo("checkout.session.cancelled");
    }

    @Test
    void getCheckoutSessionStatus_shouldReturnVerifiedSessionPayload() {
        UUID sessionId = UUID.randomUUID();
        UUID refId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        AppUser buyer = AppUser.builder().email("buyer@example.com").role(UserRole.ROLE_BUYER).build();
        buyer.setId(userId);
        when(authenticatedUserResolver.requireUser(authentication)).thenReturn(buyer);
        when(paymentService.refreshAndProcessBySessionId(sessionId, userId)).thenReturn(PaymentStatus.SUCCEEDED);
        when(paymentService.getPaymentDetailsBySessionId(sessionId, userId, false))
                .thenReturn(PaymentResponse.builder()
                        .id(UUID.randomUUID())
                        .referenceId(refId)
                        .referenceType("ORDER")
                        .checkoutSessionId(sessionId)
                        .checkoutUrl("https://kernel-core.yowyob.com/pay/checkout/" + sessionId)
                        .status(PaymentStatus.SUCCEEDED)
                        .build());

        ResponseEntity<Map<String, String>> response = controller.getCheckoutSessionStatus(sessionId, authentication);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody())
                .containsEntry("referenceId", refId.toString())
                .containsEntry("sessionId", sessionId.toString())
                .containsEntry("status", "SUCCEEDED")
                .containsEntry("referenceType", "ORDER")
                .containsEntry("checkoutUrl", "https://kernel-core.yowyob.com/pay/checkout/" + sessionId);
    }
}
