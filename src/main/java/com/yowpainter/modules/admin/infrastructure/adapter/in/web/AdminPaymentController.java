package com.yowpainter.modules.admin.infrastructure.adapter.in.web;

import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.payment.application.service.WalletService;
import com.yowpainter.modules.payment.domain.model.Wallet;
import com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto.PaymentResponse;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import com.yowpainter.shared.kernel.adapter.dto.KernelPaymentOrderResponseDto;
import com.yowpainter.shared.kernel.port.KernelPaymentOrderPort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Payments & Wallets", description = "Audit plateforme des paiements, portefeuilles et ordres Kernel (Admin)")
public class AdminPaymentController {

    private final PaymentService paymentService;
    private final WalletService walletService;
    private final KernelPaymentOrderPort kernelPaymentOrderPort;

    @GetMapping
    @Operation(summary = "Lister tous les paiements de la plateforme et calculer les volumes")
    public ResponseEntity<Map<String, Object>> listPlatformPayments() {
        List<PaymentResponse> payments = paymentService.getAllPlatformPayments();

        BigDecimal totalSalesVolume = BigDecimal.ZERO;
        long succeeded = 0;
        long pending = 0;
        long failed = 0;

        for (PaymentResponse p : payments) {
            if (p.getStatus() == PaymentStatus.SUCCEEDED) {
                succeeded++;
                if (p.getAmount() != null) {
                    totalSalesVolume = totalSalesVolume.add(p.getAmount());
                }
            } else if (p.getStatus() == PaymentStatus.PENDING) {
                pending++;
            } else if (p.getStatus() == PaymentStatus.FAILED) {
                failed++;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("payments", payments);
        result.put("totalSalesVolume", totalSalesVolume);
        result.put("estimatedPlatformRevenue", totalSalesVolume.multiply(new BigDecimal("0.10")));
        result.put("succeededCount", succeeded);
        result.put("pendingCount", pending);
        result.put("failedCount", failed);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/wallets")
    @Operation(summary = "Lister tous les portefeuilles artistes de la plateforme")
    public ResponseEntity<List<Map<String, Object>>> listAllWallets() {
        List<Wallet> wallets = walletService.getAllWallets();
        List<Map<String, Object>> response = wallets.stream().map(w -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", w.getId());
            item.put("balance", w.getBalance());
            item.put("currency", w.getCurrency());
            item.put("lastUpdatedAt", w.getLastUpdatedAt());
            item.put("blockchainWalletId", w.getBlockchainWalletId());
            item.put("blockchainFingerprint", w.getBlockchainFingerprint());
            item.put("kernelWalletId", w.getKernelWalletId());
            if (w.getArtist() != null) {
                item.put("artistId", w.getArtist().getId());
                item.put("artistName", w.getArtist().getArtistName());
                item.put("artistSlug", w.getArtist().getSlug());
                item.put("artistEmail", w.getArtist().getEmail());
                item.put("organizationId", w.getArtist().getOrganizationId());
            }
            return item;
        }).toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/kernel-orders")
    @Operation(summary = "Consulter directement les ordres de paiement côté Kernel Core (GET /api/payments/orders)")
    public ResponseEntity<List<KernelPaymentOrderResponseDto>> listKernelPaymentOrders(
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(kernelPaymentOrderPort.listPaymentOrders(limit, null));
    }

    @PostMapping("/{referenceId}/refresh")
    @Operation(summary = "Forcer la resynchronisation d'un paiement auprès du Kernel Core")
    public ResponseEntity<Map<String, String>> forceRefreshPayment(@PathVariable UUID referenceId) {
        PaymentStatus status = paymentService.refreshAndProcess(referenceId, null);
        return ResponseEntity.ok(Map.of(
                "referenceId", referenceId.toString(),
                "status", status.name()
        ));
    }
}
