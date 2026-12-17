package com.yowpainter.shared.kernel.adapter;

import com.yowpainter.shared.kernel.KernelHttpClient;
import com.yowpainter.shared.kernel.adapter.dto.KernelBillingWalletDtos.ChallengeResponse;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.*;
import com.yowpainter.shared.kernel.port.KernelCheckoutSessionPort;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class KernelCheckoutSessionHttpAdapter implements KernelCheckoutSessionPort {

    private final KernelHttpClient kernelHttpClient;

    public KernelCheckoutSessionHttpAdapter(KernelHttpClient kernelHttpClient) {
        this.kernelHttpClient = kernelHttpClient;
    }

    @Override
    public CreatedResponse createSession(CreateRequest request, UUID organizationId, String accessToken) {
        if (organizationId == null && (accessToken == null || accessToken.isBlank())) {
            return kernelHttpClient.postWithApiKey("/api/payments/checkout-sessions", request, CreatedResponse.class);
        }
        return kernelHttpClient.post("/api/payments/checkout-sessions", request, CreatedResponse.class, organizationId, accessToken);
    }

    @Override
    public SessionResponse getSession(UUID sessionId, UUID organizationId, String accessToken) {
        if (organizationId == null && (accessToken == null || accessToken.isBlank())) {
            return kernelHttpClient.getWithApiKey("/api/payments/checkout-sessions/" + sessionId, SessionResponse.class);
        }
        return kernelHttpClient.get("/api/payments/checkout-sessions/" + sessionId, SessionResponse.class, organizationId, accessToken);
    }

    @Override
    public IssueResponse cancelSession(UUID sessionId, UUID organizationId, String accessToken) {
        return kernelHttpClient.post("/api/payments/checkout-sessions/" + sessionId + "/cancel", null, IssueResponse.class, organizationId, accessToken);
    }

    @Override
    public ChallengeResponse requestWalletChallenge(UUID sessionId, ChallengeRequest request, UUID organizationId, String accessToken) {
        return kernelHttpClient.post("/api/payments/checkout-sessions/" + sessionId + "/challenge", request, ChallengeResponse.class, organizationId, accessToken);
    }

    @Override
    public IssueResponse confirmWalletPayment(UUID sessionId, ConfirmRequest request, UUID organizationId, String accessToken) {
        return kernelHttpClient.post("/api/payments/checkout-sessions/" + sessionId + "/confirm", request, IssueResponse.class, organizationId, accessToken);
    }
}
