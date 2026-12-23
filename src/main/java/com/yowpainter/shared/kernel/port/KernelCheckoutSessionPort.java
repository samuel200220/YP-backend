package com.yowpainter.shared.kernel.port;

import com.yowpainter.shared.kernel.adapter.dto.KernelBillingWalletDtos.ChallengeResponse;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.*;

import java.util.UUID;

/**
 * Port sortant vers /api/payments/checkout-sessions/** du Kernel Core (12-payment-plan).
 */
public interface KernelCheckoutSessionPort {

    CreatedResponse createSession(CreateRequest request, UUID organizationId, String accessToken);

    SessionResponse getSession(UUID sessionId, UUID organizationId, String accessToken);

    IssueResponse cancelSession(UUID sessionId, UUID organizationId, String accessToken);

    ChallengeResponse requestWalletChallenge(UUID sessionId, ChallengeRequest request, UUID organizationId, String accessToken);

    IssueResponse confirmWalletPayment(UUID sessionId, ConfirmRequest request, UUID organizationId, String accessToken);
}
