package com.yowpainter.shared.kernel.adapter;

import com.yowpainter.shared.kernel.KernelHttpClient;
import com.yowpainter.shared.kernel.adapter.dto.KernelBillingWalletDtos.*;
import com.yowpainter.shared.kernel.port.KernelBillingWalletPort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class KernelBillingWalletHttpAdapter implements KernelBillingWalletPort {

    private final KernelHttpClient kernelHttpClient;

    public KernelBillingWalletHttpAdapter(KernelHttpClient kernelHttpClient) {
        this.kernelHttpClient = kernelHttpClient;
    }

    @Override
    public WalletResponse createWallet(CreateWalletRequest request, UUID organizationId, String accessToken) {
        return kernelHttpClient.post("/api/payments/wallets", request, WalletResponse.class, organizationId, accessToken);
    }

    @Override
    public WalletResponse getWallet(UUID walletId, UUID organizationId, String accessToken) {
        return kernelHttpClient.get("/api/payments/wallets/" + walletId, WalletResponse.class, organizationId, accessToken);
    }

    @Override
    public WalletResponse getWalletByOwner(UUID ownerId, UUID organizationId, String accessToken) {
        return kernelHttpClient.get("/api/payments/wallets/owner/" + ownerId, WalletResponse.class, organizationId, accessToken);
    }

    @Override
    public WalletResponse getMyWallet(UUID organizationId, String accessToken) {
        return kernelHttpClient.get("/api/payments/wallets/mine", WalletResponse.class, organizationId, accessToken);
    }

    @Override
    public WalletResponse ensureMyWallet(CreateWalletRequest request, UUID organizationId, String accessToken) {
        return kernelHttpClient.post("/api/payments/wallets/mine", request, WalletResponse.class, organizationId, accessToken);
    }

    @Override
    public List<VisibleWalletResponse> listVisibleWallets(UUID organizationId, String accessToken) {
        return kernelHttpClient.getListWithQuery("/api/payments/wallets/visible", Map.of(), VisibleWalletResponse.class, organizationId, accessToken);
    }

    @Override
    public Boolean canOperate(UUID walletId, BigDecimal amount, UUID organizationId, String accessToken) {
        return kernelHttpClient.getWithQuery(
                "/api/payments/wallets/" + walletId + "/can-operate",
                Map.of("amount", amount.toPlainString()),
                Boolean.class,
                organizationId,
                accessToken
        );
    }

    @Override
    public List<TransactionResponse> listTransactions(UUID walletId, UUID organizationId, String accessToken) {
        return kernelHttpClient.getListWithQuery(
                "/api/payments/wallets/" + walletId + "/transactions",
                Map.of(),
                TransactionResponse.class,
                organizationId,
                accessToken
        );
    }

    @Override
    public WithdrawalAvailabilityResponse checkWithdrawalAvailability(UUID organizationId) {
        return kernelHttpClient.get("/api/payments/withdrawals/availability", WithdrawalAvailabilityResponse.class, organizationId);
    }

    @Override
    public ChallengeResponse requestWithdrawalChallenge(UUID walletId, WithdrawalChallengeRequest request, UUID organizationId, String accessToken) {
        return kernelHttpClient.post(
                "/api/payments/wallets/" + walletId + "/withdrawals/challenge",
                request,
                ChallengeResponse.class,
                organizationId,
                accessToken
        );
    }

    @Override
    public TransactionResponse withdraw(UUID walletId, WithdrawalRequest request, UUID organizationId, String accessToken) {
        return kernelHttpClient.post(
                "/api/payments/wallets/" + walletId + "/withdrawals",
                request,
                TransactionResponse.class,
                organizationId,
                accessToken
        );
    }

    @Override
    public WalletRechargeResponse recharge(UUID walletId, WalletRechargeRequest request, UUID organizationId, String accessToken) {
        return kernelHttpClient.post(
                "/api/payments/wallets/" + walletId + "/recharge",
                request,
                WalletRechargeResponse.class,
                organizationId,
                accessToken
        );
    }

    @Override
    public WalletRechargeResponse refreshRechargeOrder(UUID orderId, UUID organizationId, String accessToken) {
        return kernelHttpClient.post(
                "/api/payments/wallets/recharge-orders/" + orderId + "/refresh",
                null,
                WalletRechargeResponse.class,
                organizationId,
                accessToken
        );
    }
}
