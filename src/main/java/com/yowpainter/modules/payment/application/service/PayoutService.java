package com.yowpainter.modules.payment.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.payment.domain.model.Wallet;
import com.yowpainter.modules.payment.domain.model.WalletTransactionType;
import com.yowpainter.shared.context.RequestContext;
import com.yowpainter.shared.kernel.adapter.dto.KernelBillingWalletDtos.*;
import com.yowpainter.shared.kernel.port.KernelBillingWalletPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Service de retrait (payout) vers les artistes via le module 12-payment-plan
 * du Kernel Core (/api/payments/withdrawals/availability et
 * /api/payments/wallets/{walletId}/withdrawals/**).
 * <p>
 * Aucun debit local ni ancrage blockchain n'est effectue avant que le Kernel
 * n'ait confirme le retrait (et que la disponibilite du canal soit active).
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayoutService {

    private final WalletService walletService;
    private final ArtistRepositoryPort artistRepository;
    private final KernelBillingWalletPort kernelBillingWalletPort;

    public boolean isWithdrawalAvailable(UUID organizationId) {
        try {
            WithdrawalAvailabilityResponse response = kernelBillingWalletPort.checkWithdrawalAvailability(organizationId);
            return response != null && response.available();
        } catch (Exception ex) {
            log.warn("Impossible de verifier la disponibilite des retraits kernel: {}", ex.getMessage());
            return false;
        }
    }

    public ChallengeResponse requestWithdrawalChallenge(String artistEmail, BigDecimal amount, String overridePhone) {
        Artist artist = validateWithdrawalPreconditions(artistEmail, amount, overridePhone);
        String phone = resolvePhone(artist, overridePhone);

        if (!isWithdrawalAvailable(artist.getOrganizationId())) {
            throw new IllegalStateException(
                    "Le retrait Mobile Money est temporairement indisponible sur le Kernel Core " +
                    "(le canal de décaissement n'est pas encore activé). Votre solde reste acquis.");
        }

        Wallet wallet = walletService.ensureKernelBillingWallet(artist, RequestContext.accessToken());
        if (wallet.getKernelWalletId() == null) {
            throw new IllegalStateException("Portefeuille billing Kernel non provisionné pour cet artiste");
        }

        return kernelBillingWalletPort.requestWithdrawalChallenge(
                wallet.getKernelWalletId(),
                new WithdrawalChallengeRequest(amount, phone),
                artist.getOrganizationId(),
                RequestContext.accessToken()
        );
    }

    public String requestPayout(String artistEmail, BigDecimal amount) {
        return executeWithdrawal(artistEmail, amount, null, "MOBILE_MONEY", null, null);
    }

    public String executeWithdrawal(
            String artistEmail,
            BigDecimal amount,
            String overridePhone,
            String method,
            String challengeToken,
            String code) {

        Artist artist = validateWithdrawalPreconditions(artistEmail, amount, overridePhone);
        String phone = resolvePhone(artist, overridePhone);
        String resolvedMethod = (method == null || method.isBlank()) ? "MOBILE_MONEY" : method.toUpperCase();

        if (!isWithdrawalAvailable(artist.getOrganizationId())) {
            log.info("Payout requested for artist {} ({}), amount: {} — indisponible côté Kernel (/api/payments/withdrawals/availability = false).",
                    artist.getArtistName(), phone, amount);
            throw new IllegalStateException(
                    "Le retrait vers Mobile Money est temporairement indisponible sur le Kernel Core " +
                    "(disponibilité = false). Votre solde reste acquis et sera retirable dès activation.");
        }

        Wallet wallet = walletService.ensureKernelBillingWallet(artist, RequestContext.accessToken());
        if (wallet.getKernelWalletId() == null) {
            throw new IllegalStateException("Portefeuille billing Kernel non provisionné pour cet artiste");
        }

        String effectiveChallengeToken = challengeToken;
        String effectiveCode = code;
        if (effectiveChallengeToken == null || effectiveChallengeToken.isBlank()
                || effectiveCode == null || effectiveCode.isBlank()) {
            ChallengeResponse challenge = kernelBillingWalletPort.requestWithdrawalChallenge(
                    wallet.getKernelWalletId(),
                    new WithdrawalChallengeRequest(amount, phone),
                    artist.getOrganizationId(),
                    RequestContext.accessToken()
            );
            if (challenge == null || challenge.challengeToken() == null || challenge.codePreview() == null || challenge.codePreview().isBlank()) {
                throw new IllegalStateException("CHALLENGE_REQUIRED:" + (challenge != null ? challenge.challengeToken() : ""));
            }
            effectiveChallengeToken = challenge.challengeToken();
            effectiveCode = challenge.codePreview();
        }

        String recipientName = artist.getArtistName() != null
                ? artist.getArtistName()
                : ((artist.getFirstName() != null ? artist.getFirstName() : "") + " " + (artist.getLastName() != null ? artist.getLastName() : "")).trim();

        TransactionResponse tx = kernelBillingWalletPort.withdraw(
                wallet.getKernelWalletId(),
                new WithdrawalRequest(
                        amount,
                        wallet.getCurrency() != null ? wallet.getCurrency() : "XAF",
                        phone,
                        resolvedMethod,
                        recipientName,
                        effectiveChallengeToken,
                        effectiveCode
                ),
                artist.getOrganizationId(),
                RequestContext.accessToken()
        );

        UUID kernelTxId = tx != null ? tx.id() : null;
        String reference = tx != null && tx.reference() != null ? tx.reference()
                : (kernelTxId != null ? kernelTxId.toString() : "WD-" + System.currentTimeMillis());
        String status = tx != null && tx.status() != null ? tx.status() : "COMPLETED";

        walletService.debitWallet(
                artist,
                amount,
                WalletTransactionType.WITHDRAWAL,
                kernelTxId,
                "Retrait " + resolvedMethod + " vers " + phone + " (Réf: " + reference + ")",
                kernelTxId,
                status
        );

        return reference;
    }

    private Artist validateWithdrawalPreconditions(String artistEmail, BigDecimal amount, String overridePhone) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Montant de retrait invalide");
        }

        Artist artist = artistRepository.findByEmail(artistEmail)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouvé"));

        String phone = resolvePhone(artist, overridePhone);
        if (phone == null || phone.isBlank()) {
            throw new IllegalStateException("Numéro de retrait non configuré pour cet artiste");
        }

        Wallet wallet = walletService.getWalletForArtist(artist);
        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Solde insuffisant dans le portefeuille");
        }
        return artist;
    }

    private String resolvePhone(Artist artist, String overridePhone) {
        String raw = (overridePhone != null && !overridePhone.isBlank()) ? overridePhone : artist.getPayoutPhone();
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String digits = raw.replaceAll("\\D", "");
        if (digits.length() == 9 && digits.startsWith("6")) {
            return "237" + digits;
        }
        return digits.isEmpty() ? raw.trim() : digits;
    }
}
