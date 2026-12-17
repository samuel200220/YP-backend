package com.yowpainter.modules.payment.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.payment.domain.model.Wallet;
import com.yowpainter.modules.payment.domain.model.WalletTransaction;
import com.yowpainter.modules.payment.domain.model.WalletTransactionType;
import com.yowpainter.modules.payment.domain.port.out.WalletRepositoryPort;
import com.yowpainter.modules.payment.domain.port.out.WalletTransactionRepositoryPort;
import com.yowpainter.shared.kernel.KernelBootstrapAdminSession;
import com.yowpainter.shared.kernel.adapter.dto.KernelBillingWalletDtos;
import com.yowpainter.shared.kernel.port.KernelBillingWalletPort;
import com.yowpainter.shared.kernel.port.KernelWalletPort;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepositoryPort walletRepository;
    private final WalletTransactionRepositoryPort transactionRepository;
    private final KernelWalletPort kernelWalletPort;
    private final KernelBillingWalletPort kernelBillingWalletPort;
    private final KernelBootstrapAdminSession bootstrapAdminSession;
    private final TenantTransactionExecutor tenantTransactionExecutor;

    public Wallet getWalletForArtist(Artist artist) {
        return walletRepository.findByArtistId(artist.getId())
                .orElseGet(() -> createWallet(artist));
    }

    @Transactional
    public Wallet createWallet(Artist artist) {
        log.info("Creating new wallet for artist: {}", artist.getArtistName());
        Wallet wallet = Wallet.builder()
                .artist(artist)
                .balance(BigDecimal.ZERO)
                .currency("XAF")
                .build();
        return walletRepository.save(wallet);
    }

    @Transactional
    public Wallet createBlockchainWallet(Artist artist, String accessToken) {
        log.info("Creating new blockchain wallet for artist: {}", artist.getArtistName());

        com.yowpainter.shared.kernel.adapter.dto.KernelGeneratedWalletResponseDto generated = null;
        try {
            generated = kernelWalletPort.createWallet(artist.getOrganizationId(), artist.getArtistName() + " Wallet", accessToken);
        } catch (Exception e) {
            log.error("Failed to create wallet on kernel blockchain: {}", e.getMessage());
        }

        Wallet wallet = walletRepository.findByArtistId(artist.getId())
                .orElseGet(() -> Wallet.builder()
                        .artist(artist)
                        .balance(BigDecimal.ZERO)
                        .currency("XAF")
                        .build());

        if (generated != null) {
            wallet.setBlockchainWalletId(generated.id());
            wallet.setBlockchainPublicKey(generated.publicKey());
            wallet.setBlockchainPrivateKey(generated.privateKey());
            wallet.setBlockchainFingerprint(generated.fingerprint());
        }

        // Provisionner egalement le wallet billing kernel (12-payment-plan)
        tryProvisionKernelBillingWallet(wallet, artist, accessToken);

        return walletRepository.save(wallet);
    }

    /**
     * S'assure que le wallet dispose d'un {@code kernelWalletId} dans le module
     * 12-payment-plan (/api/payments/wallets) afin de pouvoir verifier l'eligibilite
     * et executer les retraits / transactions kernel.
     */
    @Transactional
    public Wallet ensureKernelBillingWallet(Artist artist, String accessToken) {
        Wallet wallet = getWalletForArtist(artist);
        if (wallet.getKernelWalletId() != null || artist.getOrganizationId() == null) {
            return wallet;
        }
        tryProvisionKernelBillingWallet(wallet, artist, accessToken);
        return walletRepository.save(wallet);
    }

    private void tryProvisionKernelBillingWallet(Wallet wallet, Artist artist, String accessToken) {
        if (artist.getOrganizationId() == null) {
            return;
        }
        String token = (accessToken != null && !accessToken.isBlank())
                ? accessToken
                : safeBootstrapToken();
        try {
            KernelBillingWalletDtos.WalletResponse existing = kernelBillingWalletPort.getWalletByOwner(
                    artist.getOrganizationId(), artist.getOrganizationId(), token);
            if (existing != null && existing.id() != null) {
                wallet.setKernelWalletId(existing.id());
                return;
            }
        } catch (Exception ignored) {
            // Absent : on tente la creation ci-dessous.
        }
        try {
            KernelBillingWalletDtos.WalletResponse created = kernelBillingWalletPort.createWallet(
                    new KernelBillingWalletDtos.CreateWalletRequest(
                            artist.getOrganizationId(),
                            "ORGANIZATION",
                            artist.getArtistName() != null ? artist.getArtistName() : artist.getSlug()
                    ),
                    artist.getOrganizationId(),
                    token
            );
            if (created != null && created.id() != null) {
                wallet.setKernelWalletId(created.id());
            }
        } catch (Exception e) {
            log.warn("Provisioning kernel billing wallet differe pour {}: {}", artist.getEmail(), e.getMessage());
        }
    }

    private String safeBootstrapToken() {
        try {
            return bootstrapAdminSession.getBootstrapAdminAccessToken();
        } catch (Exception ex) {
            return null;
        }
    }

    @Transactional
    public void creditWallet(Artist artist, BigDecimal amount, WalletTransactionType type, UUID referenceId, String description) {
        Wallet wallet = getWalletForArtist(artist);

        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepository.save(wallet);

        WalletTransaction transaction = WalletTransaction.builder()
                .wallet(wallet)
                .amount(amount)
                .type(type)
                .referenceId(referenceId)
                .description(description)
                .status("COMPLETED")
                .build();
        transactionRepository.save(transaction);

        scheduleBlockchainAnchoring(wallet, transaction);

        log.info("Credited {} to wallet of artist {} (Type: {})", amount, artist.getArtistName(), type);
    }

    @Transactional
    public void debitWallet(Artist artist, BigDecimal amount, WalletTransactionType type, UUID referenceId, String description) {
        debitWallet(artist, amount, type, referenceId, description, null, "COMPLETED");
    }

    @Transactional
    public void debitWallet(Artist artist, BigDecimal amount, WalletTransactionType type, UUID referenceId,
                            String description, UUID kernelTransactionId, String status) {
        Wallet wallet = getWalletForArtist(artist);

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Solde insuffisant dans le portefeuille");
        }

        wallet.setBalance(wallet.getBalance().subtract(amount));
        walletRepository.save(wallet);

        WalletTransaction transaction = WalletTransaction.builder()
                .wallet(wallet)
                .amount(amount.negate())
                .type(type)
                .referenceId(referenceId)
                .description(description)
                .kernelTransactionId(kernelTransactionId)
                .status(status != null ? status : "COMPLETED")
                .build();
        transactionRepository.save(transaction);

        scheduleBlockchainAnchoring(wallet, transaction);

        log.info("Debited {} from wallet of artist {} (Type: {})", amount, artist.getArtistName(), type);
    }

    /**
     * Synthese financiere pour le dashboard artiste : solde, revenus totaux,
     * ventes du mois courant, total retire et parametres de retrait.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getWalletSummary(Artist artist) {
        Wallet wallet = getWalletForArtist(artist);
        List<WalletTransaction> txs = transactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId());

        YearMonth currentMonth = YearMonth.now();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal monthlyRevenue = BigDecimal.ZERO;
        BigDecimal totalWithdrawn = BigDecimal.ZERO;

        for (WalletTransaction tx : txs) {
            if (tx.getType() == WalletTransactionType.SALE && tx.getAmount() != null) {
                totalRevenue = totalRevenue.add(tx.getAmount());
                if (tx.getCreatedAt() != null && YearMonth.from(tx.getCreatedAt()).equals(currentMonth)) {
                    monthlyRevenue = monthlyRevenue.add(tx.getAmount());
                }
            } else if (tx.getType() == WalletTransactionType.WITHDRAWAL && tx.getAmount() != null) {
                totalWithdrawn = totalWithdrawn.add(tx.getAmount().abs());
            }
        }

        Map<String, Object> summary = new java.util.HashMap<>();
        summary.put("walletId", wallet.getId());
        summary.put("balance", wallet.getBalance());
        summary.put("currency", wallet.getCurrency());
        summary.put("totalRevenue", totalRevenue);
        summary.put("monthlyRevenue", monthlyRevenue);
        summary.put("totalWithdrawn", totalWithdrawn);
        summary.put("transactionsCount", txs.size());
        summary.put("blockchainWalletId", wallet.getBlockchainWalletId());
        summary.put("blockchainFingerprint", wallet.getBlockchainFingerprint());
        summary.put("kernelWalletId", wallet.getKernelWalletId());
        summary.put("payoutPhone", artist.getPayoutPhone());
        summary.put("payoutNetwork", artist.getPayoutNetwork());
        summary.put("lastUpdatedAt", wallet.getLastUpdatedAt());
        return summary;
    }

    public List<Wallet> getAllWallets() {
        return walletRepository.findAll();
    }

    private record AnchorCommand(
            UUID transactionId,
            String transactionType,
            BigDecimal amount,
            UUID referenceId,
            UUID organizationId,
            String publicKey,
            String privateKey
    ) {}

    private void scheduleBlockchainAnchoring(Wallet wallet, WalletTransaction transaction) {
        if (wallet.getBlockchainWalletId() == null) {
            log.warn("Wallet has no blockchain wallet ID, skipping blockchain anchoring.");
            return;
        }

        AnchorCommand command = new AnchorCommand(
                transaction.getId(),
                transaction.getType().name(),
                transaction.getAmount(),
                transaction.getReferenceId(),
                wallet.getArtist().getOrganizationId(),
                wallet.getBlockchainPublicKey(),
                wallet.getBlockchainPrivateKey()
        );

        if (!org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            anchorOnBlockchain(command);
            return;
        }
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        anchorOnBlockchain(command);
                    }
                });
    }

    private void anchorOnBlockchain(AnchorCommand anchor) {
        try {
            String adminToken = bootstrapAdminSession.getBootstrapAdminAccessToken();
            String payload = String.format("{\"transactionId\":\"%s\",\"type\":\"%s\",\"amount\":%f,\"referenceId\":\"%s\"}",
                    anchor.transactionId(), anchor.transactionType(), anchor.amount().doubleValue(), anchor.referenceId());

            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            String payloadHashVal = hexString.toString();

            String signature = kernelWalletPort.signPayload(anchor.privateKey(), payloadHashVal, adminToken);

            var command = new com.yowpainter.shared.kernel.adapter.dto.KernelSubmitTransactionRequestDto(
                    anchor.organizationId(),
                    "COMOPS_MAIN",
                    anchor.transactionType(),
                    "YOWPAINTER_WALLET",
                    anchor.transactionId().toString(),
                    payload,
                    payloadHashVal,
                    anchor.publicKey(),
                    signature
            );

            var txResponse = kernelWalletPort.submitTransaction(command, adminToken);

            tenantTransactionExecutor.execute(() -> transactionRepository.findById(anchor.transactionId())
                    .ifPresent(tx -> {
                        tx.setBlockchainTxId(txResponse.id());
                        tx.setBlockchainTxHash(txResponse.transactionHash());
                        transactionRepository.save(tx);
                    }));

            log.info("Successfully anchored transaction {} on blockchain with txHash: {}",
                    anchor.transactionId(), txResponse.transactionHash());
        } catch (Exception ex) {
            log.error("Failed to anchor transaction {} on blockchain: {}", anchor.transactionId(), ex.getMessage(), ex);
        }
    }

    public List<WalletTransaction> getTransactionHistory(UUID artistId) {
        Wallet wallet = walletRepository.findByArtistId(artistId)
                .orElseThrow(() -> new IllegalArgumentException("Portefeuille non trouvé"));
        return transactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId());
    }
}
