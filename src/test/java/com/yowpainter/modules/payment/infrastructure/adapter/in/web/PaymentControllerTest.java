package com.yowpainter.modules.payment.infrastructure.adapter.in.web;

import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto.PaymentResponse;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.WebhookPayload;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.Authentication;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private PaymentController paymentController;
    @MockitoBean private PaymentService paymentService;
    @MockitoBean private AuthenticatedUserResolver userResolver;

    @Test
    void publicCallbackHandlesSuccessFailureAndIgnoresMissingReference() throws Exception {
        mockMvc.perform(post("/api/payment/callback").contentType("application/json")
                        .content("{\"status\":\"SUCCESSFUL\",\"reference\":\"k-1\",\"external_reference\":\"order-1\"}"))
                .andExpect(status().isOk()).andExpect(content().string("Received"));
        mockMvc.perform(post("/api/payment/callback").contentType("application/json")
                        .content("{\"status\":\"FAILED\",\"reference\":\"k-2\",\"external_reference\":\"order-2\"}"))
                .andExpect(status().isOk()).andExpect(content().string("Received"));
        mockMvc.perform(post("/api/payment/callback").contentType("application/json")
                        .content("{\"status\":\"SUCCESSFUL\",\"reference\":\"k-3\"}"))
                .andExpect(status().isOk()).andExpect(content().string("Ignored"));

        verify(paymentService).processSuccessfulPayment("k-1", "order-1");
        verify(paymentService).processFailedPayment("k-2", "order-2", "FAILED");
        verifyNoMoreInteractions(paymentService);
    }

    @Test
    @WithMockUser
    void authenticatedUserCanReadPaymentHistoryAndRefreshStatus() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID referenceId = UUID.randomUUID();
        when(userResolver.requireEmail(any())).thenReturn("buyer@example.com");
        when(userResolver.requireUserId(any())).thenReturn(userId);
        when(userResolver.requireUser(any())).thenReturn(
                AppUser.builder().id(userId).email("buyer@example.com").role(UserRole.ROLE_BUYER).build());
        when(paymentService.getPaymentHistory("buyer@example.com")).thenReturn(List.of(
                PaymentResponse.builder().referenceId(referenceId).status(PaymentStatus.PENDING).build()));
        when(paymentService.refreshAndProcess(referenceId, userId)).thenReturn(PaymentStatus.SUCCEEDED);
        when(paymentService.getPaymentDetails(referenceId, userId, false)).thenReturn(
                PaymentResponse.builder().referenceId(referenceId).status(PaymentStatus.SUCCEEDED).build());

        mockMvc.perform(get("/api/payment/history")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].referenceId").value(referenceId.toString()));
        mockMvc.perform(get("/api/payment/status/" + referenceId)
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceId").value(referenceId.toString()))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"));
        mockMvc.perform(get("/api/payment/status/not-a-uuid")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer"))).andExpect(status().isBadRequest());

        verify(paymentService).getPaymentHistory("buyer@example.com");
        verify(paymentService).refreshAndProcess(referenceId, userId);
    }

    @Test
    void historyAndStatusArePrivateButCallbackIsPublic() throws Exception {
        UUID referenceId = UUID.randomUUID();
        mockMvc.perform(get("/api/payment/history")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/payment/status/" + referenceId)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/payment/callback").contentType("application/json")
                        .content("{\"status\":\"FAILED\",\"external_reference\":\"order-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser
    void callbackFailuresDoNotLeakInternalExceptions() throws Exception {
        doThrow(new IllegalStateException("private detail"))
                .when(paymentService).processSuccessfulPayment("kernel-id", "order-id");

        mockMvc.perform(post("/api/payment/callback").contentType("application/json")
                        .content("{\"status\":\"SUCCESSFUL\",\"reference\":\"kernel-id\",\"external_reference\":\"order-id\"}"))
                .andExpect(status().isOk()).andExpect(content().string("Received"));
    }

    @Test
    void checkoutWebhookDelegatesToPaymentServiceAndReturnsResolvedStatus() {
        UUID sessionId = UUID.randomUUID();
        WebhookPayload payload = new WebhookPayload(
                "checkout.session.paid", sessionId, "PAID", "yowpainter-order-123", Instant.now());
        when(paymentService.handleCheckoutWebhook(payload)).thenReturn(PaymentStatus.SUCCEEDED);

        ResponseEntity<Map<String, String>> response = paymentController.handleCheckoutWebhook(payload);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).containsEntry("received", "true").containsEntry("status", "SUCCEEDED");
        verify(paymentService).handleCheckoutWebhook(payload);
    }

    @Test
    void paymentCallbackWithCheckoutSessionFormatDelegatesToCheckoutWebhook() {
        UUID sessionId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "event", "checkout.session.cancelled",
                "sessionId", sessionId.toString(),
                "status", "CANCELLED",
                "reference", "yowpainter-order-456"
        );
        when(paymentService.handleCheckoutWebhook(any())).thenReturn(PaymentStatus.FAILED);

        ResponseEntity<String> response = paymentController.handlePaymentCallback(payload);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        ArgumentCaptor<WebhookPayload> captor = ArgumentCaptor.forClass(WebhookPayload.class);
        verify(paymentService).handleCheckoutWebhook(captor.capture());
        assertThat(captor.getValue().sessionId()).isEqualTo(sessionId);
        assertThat(captor.getValue().event()).isEqualTo("checkout.session.cancelled");
    }

    @Test
    void checkoutSessionStatusReturnsVerifiedSessionDetails() {
        UUID sessionId = UUID.randomUUID();
        UUID referenceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Authentication authentication = mock(Authentication.class);
        AppUser buyer = AppUser.builder().email("buyer@example.com").role(UserRole.ROLE_BUYER).build();
        buyer.setId(userId);
        when(userResolver.requireUser(authentication)).thenReturn(buyer);
        when(paymentService.refreshAndProcessBySessionId(sessionId, userId)).thenReturn(PaymentStatus.SUCCEEDED);
        when(paymentService.getPaymentDetailsBySessionId(sessionId, userId, false))
                .thenReturn(PaymentResponse.builder()
                        .id(UUID.randomUUID())
                        .referenceId(referenceId)
                        .referenceType("ORDER")
                        .checkoutSessionId(sessionId)
                        .checkoutUrl("https://kernel-core.yowyob.com/pay/checkout/" + sessionId)
                        .status(PaymentStatus.SUCCEEDED)
                        .build());

        ResponseEntity<Map<String, String>> response =
                paymentController.getCheckoutSessionStatus(sessionId, authentication);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody())
                .containsEntry("referenceId", referenceId.toString())
                .containsEntry("sessionId", sessionId.toString())
                .containsEntry("status", "SUCCEEDED")
                .containsEntry("referenceType", "ORDER")
                .containsEntry("checkoutUrl", "https://kernel-core.yowyob.com/pay/checkout/" + sessionId);
    }
}
