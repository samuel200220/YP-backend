package com.yowpainter.shared.kernel.adapter.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * DTOs alignes sur le Swagger kernel 12-payment-plan (/api/payments/wallets/** et /api/payments/withdrawals/**).
 */
public final class KernelBillingWalletDtos {

    private KernelBillingWalletDtos() {}

    public record CreateWalletRequest(
            UUID ownerId,
            String ownerType,
            String ownerName
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WalletResponse(
            UUID id,
            UUID ownerId,
            String ownerType,
            String ownerName,
            BigDecimal balance,
            Instant createdAt,
            Instant updatedAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VisibleWalletResponse(
            String scope,
            UUID agencyId,
            String agencyName,
            WalletResponse wallet
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TransactionResponse(
            UUID id,
            UUID walletId,
            BigDecimal amount,
            String type,
            String status,
            String reference,
            Instant createdAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WithdrawalAvailabilityResponse(
            boolean available
    ) {}

    public record WithdrawalChallengeRequest(
            BigDecimal amount,
            String phoneNumber
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChallengeResponse(
            String challengeToken,
            Long expiresInSeconds,
            String codePreview
    ) {}

    public record WithdrawalRequest(
            BigDecimal amount,
            String currency,
            String phoneNumber,
            String method,
            String recipientName,
            String challengeToken,
            String code
    ) {}

    public record WalletRechargeRequest(
            BigDecimal amount,
            String currency,
            String clientId,
            String provider,
            String method,
            String payerReference,
            String idempotencyKey
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WalletRechargeResponse(
            UUID orderId,
            UUID walletId,
            UUID paymentOrderId,
            UUID transactionId,
            String status,
            BigDecimal amount,
            String currency,
            String redirectUrl,
            String providerReference,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
