package com.yowpainter.modules.payment.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.shop.domain.model.Payment;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import com.yowpainter.modules.shop.domain.port.out.PaymentRepositoryPort;
import com.yowpainter.shared.context.OrganizationContext;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Rattrapage des paiements restes en attente.
 * <p>
 * Un webhook peut se perdre (reseau, redemarrage, environnement local sans HTTPS public).
 * On relit periodiquement les sessions de caisse ({@code GET /api/payments/checkout-sessions/{id}})
 * aupres du Kernel Core pour confirmer les paiements regles ou clore les sessions expirees/annulees.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentPollingService {

    private final PaymentRepositoryPort paymentRepository;
    private final PaymentService paymentService;
    private final ArtistRepositoryPort artistRepository;
    private final TenantTransactionExecutor tenantTransactionExecutor;

    private volatile boolean applicationReady;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        applicationReady = true;
    }

    /** Toutes les 5 minutes, on rattrape les paiements en attente depuis plus de 3 min. */
    @Scheduled(fixedDelay = 300000)
    public void pollPendingPayments() {
        if (!applicationReady) {
            return;
        }

        List<Artist> activeArtists;
        try {
            activeArtists = artistRepository.findByStatus("ACTIVE");
        } catch (Exception e) {
            log.error("Failed to query active artists for payment polling", e);
            return;
        }

        for (Artist artist : activeArtists) {
            if (artist.getOrganizationId() == null) {
                continue;
            }
            List<Payment> pendingPayments;
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                LocalDateTime cutoff = LocalDateTime.now().minusMinutes(3);
                pendingPayments = tenantTransactionExecutor.execute(
                        () -> paymentRepository.findByStatusAndCreatedAtBefore(PaymentStatus.PENDING, cutoff));
            } catch (Exception e) {
                log.error("Failed to poll payments for tenant {}", artist.getOrganizationId(), e);
                continue;
            } finally {
                OrganizationContext.clear();
            }

            for (Payment payment : pendingPayments) {
                refreshPayment(payment);
            }
        }
    }

    private void refreshPayment(Payment payment) {
        if (payment.getCheckoutSessionId() == null && payment.getKernelOrderId() == null) {
            log.warn("Paiement {} en attente sans session/ordre kernel : rien a rafraichir.", payment.getId());
            return;
        }
        try {
            PaymentStatus status = paymentService.refreshAndProcess(payment.getReferenceId(), null);
            if (status != PaymentStatus.PENDING) {
                log.info("Rattrapage : paiement {} mis a jour vers {} apres lecture Kernel.", payment.getId(), status);
            }
        } catch (Exception e) {
            log.error("Echec du rafraichissement du paiement {} aupres du kernel : {}", payment.getId(), e.getMessage());
        }
    }
}
