package com.yowpainter.modules.payment.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto.PaymentResponse;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.WebhookPayload;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Paiements — encaissement délégué à la Caisse Yowyob (Kernel Core /api/payments/checkout-sessions)")
public class PaymentController {

    private final PaymentService paymentService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @PostMapping("/webhook")
    @Operation(summary = "Webhook Caisse Yowyob (checkout.session.paid / checkout.session.cancelled — toujours revérifié auprès du Kernel)")
    public ResponseEntity<Map<String, String>> handleCheckoutWebhook(@RequestBody WebhookPayload payload) {
        log.info("Received YowYob checkout webhook: event={}, sessionId={}, status={}, reference={}",
                payload != null ? payload.event() : null,
                payload != null ? payload.sessionId() : null,
                payload != null ? payload.status() : null,
                payload != null ? payload.reference() : null);

        try {
            PaymentStatus resolved = paymentService.handleCheckoutWebhook(payload);
            Map<String, String> response = new HashMap<>();
            response.put("received", "true");
            if (resolved != null) {
                response.put("status", resolved.name());
            }
            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            log.error("Echec du traitement du webhook checkout : {}", ex.getMessage());
            return ResponseEntity.ok(Map.of("received", "true"));
        }
    }

    @PostMapping("/callback")
    @Operation(summary = "Notification de paiement du Kernel (supporte le format Checkout Session et le format historique)")
    public ResponseEntity<String> handlePaymentCallback(@RequestBody Map<String, Object> payload) {
        log.info("Received payment callback: {}", payload);

        if (payload == null || payload.isEmpty()) {
            return ResponseEntity.ok("Ignored");
        }

        // Format Caisse Yowyob : { event, sessionId, status, reference, occurredAt }
        Object sessionIdRaw = payload.get("sessionId");
        Object eventRaw = payload.get("event");
        if (sessionIdRaw != null || (eventRaw != null && String.valueOf(eventRaw).startsWith("checkout.session."))) {
            UUID sessionId = null;
            if (sessionIdRaw != null && !String.valueOf(sessionIdRaw).isBlank()) {
                try {
                    sessionId = UUID.fromString(String.valueOf(sessionIdRaw).trim());
                } catch (IllegalArgumentException ex) {
                    log.warn("Callback checkout avec sessionId invalide : {}", sessionIdRaw);
                }
            }
            WebhookPayload webhookPayload = new WebhookPayload(
                    eventRaw != null ? String.valueOf(eventRaw) : null,
                    sessionId,
                    payload.get("status") != null ? String.valueOf(payload.get("status")) : null,
                    payload.get("reference") != null ? String.valueOf(payload.get("reference")) : null,
                    null
            );
            try {
                paymentService.handleCheckoutWebhook(webhookPayload);
            } catch (Exception ex) {
                log.error("Echec du traitement du callback checkout : {}", ex.getMessage());
            }
            return ResponseEntity.ok("Received");
        }

        // Format historique : { status, reference, external_reference }
        String status = payload.get("status") != null ? String.valueOf(payload.get("status")) : null;
        String reference = payload.get("reference") != null ? String.valueOf(payload.get("reference")) : null;
        String externalReference = payload.get("external_reference") != null ? String.valueOf(payload.get("external_reference")) : null;

        if (externalReference == null || externalReference.isBlank()) {
            log.warn("Callback de paiement sans sessionId ni external_reference — ignoré.");
            return ResponseEntity.ok("Ignored");
        }

        try {
            if ("SUCCESSFUL".equalsIgnoreCase(status) || "SUCCESS".equalsIgnoreCase(status)
                    || "SUCCEEDED".equalsIgnoreCase(status) || "PAID".equalsIgnoreCase(status)) {
                paymentService.processSuccessfulPayment(reference, externalReference);
            } else {
                paymentService.processFailedPayment(reference, externalReference, status);
            }
        } catch (Exception ex) {
            log.error("Echec du traitement du callback de paiement pour {} : {}", externalReference, ex.getMessage());
            return ResponseEntity.ok("Received");
        }

        return ResponseEntity.ok("Received");
    }

    @GetMapping("/history")
    @Operation(summary = "Consulter son historique de paiements (Acheteur)")
    public ResponseEntity<List<PaymentResponse>> getPaymentHistory(Authentication authentication) {
        String email = authenticatedUserResolver.requireEmail(authentication);
        return ResponseEntity.ok(paymentService.getPaymentHistory(email));
    }

    @GetMapping("/received")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Consulter les paiements reçus dans son espace (Artiste)")
    public ResponseEntity<List<PaymentResponse>> getReceivedPayments(Authentication authentication) {
        Artist artist = authenticatedUserResolver.requireArtist(authentication);
        return ResponseEntity.ok(paymentService.getReceivedPaymentsForArtist(artist));
    }

    @GetMapping("/{referenceId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consulter le détail d'un paiement par sa référence métier")
    public ResponseEntity<PaymentResponse> getPaymentDetails(
            @PathVariable UUID referenceId,
            Authentication authentication) {
        AppUser user = authenticatedUserResolver.requireUser(authentication);
        boolean isAdmin = user.getRole() == UserRole.ROLE_ADMIN;
        return ResponseEntity.ok(paymentService.getPaymentDetails(referenceId, user.getId(), isAdmin));
    }

    @GetMapping("/status/{referenceId}")
    @Operation(summary = "Statut d'un paiement (vérifié auprès du Kernel via GET /api/payments/checkout-sessions/{id})")
    public ResponseEntity<Map<String, String>> getPaymentStatus(
            @PathVariable UUID referenceId,
            Authentication authentication) {
        AppUser user = authenticatedUserResolver.requireUser(authentication);
        boolean isAdmin = user.getRole() == UserRole.ROLE_ADMIN;
        UUID expectedUserId = isAdmin ? null : user.getId();
        PaymentStatus status = paymentService.refreshAndProcess(referenceId, expectedUserId);
        PaymentResponse details = paymentService.getPaymentDetails(referenceId, user.getId(), isAdmin);
        return ResponseEntity.ok(toStatusResponse(referenceId, status, details));
    }

    @GetMapping("/sessions/{sessionId}/status")
    @Operation(summary = "Statut d'un paiement par identifiant de session Caisse Yowyob (vérifié auprès du Kernel)")
    public ResponseEntity<Map<String, String>> getCheckoutSessionStatus(
            @PathVariable UUID sessionId,
            Authentication authentication) {
        AppUser user = authenticatedUserResolver.requireUser(authentication);
        boolean isAdmin = user.getRole() == UserRole.ROLE_ADMIN;
        UUID expectedUserId = isAdmin ? null : user.getId();
        PaymentStatus status = paymentService.refreshAndProcessBySessionId(sessionId, expectedUserId);
        PaymentResponse details = paymentService.getPaymentDetailsBySessionId(sessionId, user.getId(), isAdmin);
        return ResponseEntity.ok(toStatusResponse(details.getReferenceId(), status, details));
    }

    private Map<String, String> toStatusResponse(UUID referenceId, PaymentStatus status, PaymentResponse details) {
        Map<String, String> response = new HashMap<>();
        if (referenceId != null) response.put("referenceId", referenceId.toString());
        response.put("status", status.name());
        if (details.getId() != null) response.put("paymentId", details.getId().toString());
        if (details.getCheckoutSessionId() != null) {
            response.put("checkoutSessionId", details.getCheckoutSessionId().toString());
            response.put("sessionId", details.getCheckoutSessionId().toString());
        }
        if (details.getKernelOrderId() != null) response.put("kernelOrderId", details.getKernelOrderId());
        if (details.getCheckoutUrl() != null) {
            response.put("checkoutUrl", details.getCheckoutUrl());
            response.put("redirectUrl", details.getCheckoutUrl());
        } else if (details.getRedirectUrl() != null) {
            response.put("redirectUrl", details.getRedirectUrl());
        }
        if (details.getReferenceType() != null) response.put("referenceType", details.getReferenceType());
        if (details.getFailureReason() != null) response.put("failureReason", details.getFailureReason());
        return response;
    }
}
