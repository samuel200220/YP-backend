package com.yowpainter.modules.payment.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.payment.application.service.PayoutService;
import com.yowpainter.modules.payment.application.service.WalletService;
import com.yowpainter.modules.payment.domain.model.Wallet;
import com.yowpainter.modules.payment.domain.model.WalletTransaction;
import com.yowpainter.shared.kernel.adapter.dto.KernelBillingWalletDtos.ChallengeResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
@Tag(name = "Wallet & Payout", description = "Gestion des gains, synthèse financière et retraits pour les artistes")
public class WalletController {

    private final WalletService walletService;
    private final PayoutService payoutService;
    private final ArtistRepositoryPort artistRepository;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @GetMapping("/balance")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Consulter son solde actuel (Artiste)")
    public ResponseEntity<Wallet> getBalance(Authentication authentication) {
        Artist artist = authenticatedUserResolver.requireArtist(authentication);
        return ResponseEntity.ok(walletService.getWalletForArtist(artist));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Consulter la synthèse financière complète du portefeuille (Artiste)")
    public ResponseEntity<Map<String, Object>> getSummary(Authentication authentication) {
        Artist artist = authenticatedUserResolver.requireArtist(authentication);
        return ResponseEntity.ok(walletService.getWalletSummary(artist));
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Consulter l'historique des transactions financières")
    public ResponseEntity<List<WalletTransaction>> getTransactionHistory(Authentication authentication) {
        Artist artist = authenticatedUserResolver.requireArtist(authentication);
        return ResponseEntity.ok(walletService.getTransactionHistory(artist.getId()));
    }

    @GetMapping("/withdrawals/availability")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Vérifier la disponibilité des retraits côté Kernel Core")
    public ResponseEntity<Map<String, Boolean>> getWithdrawalAvailability(Authentication authentication) {
        Artist artist = authenticatedUserResolver.requireArtist(authentication);
        boolean available = payoutService.isWithdrawalAvailable(artist.getOrganizationId());
        return ResponseEntity.ok(Map.of("available", available));
    }

    @PostMapping("/withdraw/challenge")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Demander un challenge OTP de confirmation pour un retrait")
    public ResponseEntity<ChallengeResponse> requestWithdrawalChallenge(
            Authentication authentication,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String phoneNumber) {
        String email = authenticatedUserResolver.requireEmail(authentication);
        return ResponseEntity.ok(payoutService.requestWithdrawalChallenge(email, amount, phoneNumber));
    }

    @PostMapping("/withdraw")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Demander un virement Mobile Money de ses gains")
    public ResponseEntity<Map<String, String>> requestPayout(
            Authentication authentication,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String phoneNumber,
            @RequestParam(required = false, defaultValue = "MOBILE_MONEY") String method,
            @RequestParam(required = false) String challengeToken,
            @RequestParam(required = false) String code) {
        String email = authenticatedUserResolver.requireEmail(authentication);
        String reference = payoutService.executeWithdrawal(email, amount, phoneNumber, method, challengeToken, code);
        return ResponseEntity.ok(Map.of(
                "message", "Retrait initié avec succès",
                "providerReference", reference
        ));
    }

    @PostMapping("/settings/payout")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Configurer ses informations de retrait (Mobile Money)")
    public ResponseEntity<Map<String, String>> updatePayoutSettings(
            Authentication authentication,
            @RequestParam String phoneNumber,
            @RequestParam String network) {
        Artist artist = authenticatedUserResolver.requireArtist(authentication);
        artist.setPayoutPhone(phoneNumber);
        artist.setPayoutNetwork(network);
        artistRepository.save(artist);
        return ResponseEntity.ok(Map.of(
                "payoutPhone", artist.getPayoutPhone(),
                "payoutNetwork", artist.getPayoutNetwork()
        ));
    }
}
