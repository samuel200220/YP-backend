package com.yowpainter.shared.kernel.adapter.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTOs alignes sur le contrat Caisse Yowyob (/api/payments/checkout-sessions/**).
 */
public final class KernelCheckoutSessionDtos {

    private KernelCheckoutSessionDtos() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CheckoutItem(
            String label,
            String description,
            Integer quantity,
            BigDecimal unitAmount
    ) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CreateRequest(
            UUID merchantOrganizationId,
            UUID merchantAgencyId,
            List<CheckoutItem> items,
            String currency,
            String reference,
            String returnUrl,
            String webhookUrl,
            Integer validitySeconds
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SessionResponse(
            UUID id,
            String status,
            UUID merchantOrganizationId,
            UUID merchantAgencyId,
            List<CheckoutItem> items,
            BigDecimal amount,
            String currency,
            String reference,
            String returnUrl,
            UUID transactionId,
            Instant createdAt,
            Instant expiresAt,
            Instant completedAt
    ) {
        public boolean isPaid() {
            return status != null && "PAID".equalsIgnoreCase(status.trim());
        }

        public boolean isCancelledOrExpired() {
            if (status == null) {
                return false;
            }
            String s = status.trim().toUpperCase();
            return "CANCELLED".equals(s) || "EXPIRED".equals(s);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreatedResponse(
            SessionResponse session,
            String checkoutUrl
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WebhookPayload(
            String event,
            UUID sessionId,
            String status,
            String reference,
            Instant occurredAt
    ) {}

    public record ChallengeRequest(UUID walletId) {}

    public record ConfirmRequest(
            UUID walletId,
            String challengeToken,
            String code
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IssueResponse(
            UUID sessionId,
            String status,
            BigDecimal amount,
            String currency
    ) {}
}
