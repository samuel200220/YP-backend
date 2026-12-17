package com.yowpainter.shared.kernel.port;

import com.yowpainter.shared.kernel.adapter.dto.KernelBillingWalletDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Port sortant vers les wallets & retraits du module 12-payment-plan du Kernel Core
 * (/api/payments/wallets/** et /api/payments/withdrawals/**).
 */
public interface KernelBillingWalletPort {

    WalletResponse createWallet(CreateWalletRequest request, UUID organizationId, String accessToken);

    WalletResponse getWallet(UUID walletId, UUID organizationId, String accessToken);

    WalletResponse getWalletByOwner(UUID ownerId, UUID organizationId, String accessToken);

    WalletResponse getMyWallet(UUID organizationId, String accessToken);

    WalletResponse ensureMyWallet(CreateWalletRequest request, UUID organizationId, String accessToken);

    List<VisibleWalletResponse> listVisibleWallets(UUID organizationId, String accessToken);

    Boolean canOperate(UUID walletId, BigDecimal amount, UUID organizationId, String accessToken);

    List<TransactionResponse> listTransactions(UUID walletId, UUID organizationId, String accessToken);

    WithdrawalAvailabilityResponse checkWithdrawalAvailability(UUID organizationId);

    ChallengeResponse requestWithdrawalChallenge(UUID walletId, WithdrawalChallengeRequest request, UUID organizationId, String accessToken);

    TransactionResponse withdraw(UUID walletId, WithdrawalRequest request, UUID organizationId, String accessToken);

    WalletRechargeResponse recharge(UUID walletId, WalletRechargeRequest request, UUID organizationId, String accessToken);

    WalletRechargeResponse refreshRechargeOrder(UUID orderId, UUID organizationId, String accessToken);
}
