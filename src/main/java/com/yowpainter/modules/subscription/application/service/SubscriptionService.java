package com.yowpainter.modules.subscription.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.payment.application.service.PaymentInitiationResult;
import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.subscription.domain.model.Subscription;
import com.yowpainter.modules.subscription.domain.model.SubscriptionPlan;
import com.yowpainter.modules.subscription.domain.port.out.SubscriptionRepositoryPort;
import com.yowpainter.shared.context.OrganizationContext;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class SubscriptionService {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final ArtistRepositoryPort artistRepository;
    private final PaymentService paymentService;
    private final TenantTransactionExecutor tenantTransactionExecutor;

    public SubscriptionService(
            SubscriptionRepositoryPort subscriptionRepository,
            ArtistRepositoryPort artistRepository,
            @Lazy PaymentService paymentService,
            TenantTransactionExecutor tenantTransactionExecutor) {
        this.subscriptionRepository = subscriptionRepository;
        this.artistRepository = artistRepository;
        this.paymentService = paymentService;
        this.tenantTransactionExecutor = tenantTransactionExecutor;
    }

    public Subscription getSubscriptionForArtist(String email) {
        Artist artist = artistRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouvé"));
        return subscriptionRepository.findByArtistId(artist.getId())
                .orElseGet(() -> createDefaultSubscription(artist.getId()));
    }

    @Transactional
    public Subscription createDefaultSubscription(UUID artistId) {
        return subscriptionRepository.save(Subscription.builder()
                .artistId(artistId)
                .plan(SubscriptionPlan.FREE)
                .startDate(LocalDateTime.now())
                .isActive(true)
                .build());
    }

    @Transactional
    public void upgradePlan(String email, SubscriptionPlan plan) {
        Artist artist = artistRepository.findByEmail(email).orElseThrow();
        Subscription sub = subscriptionRepository.findByArtistId(artist.getId())
                .orElseGet(() -> createDefaultSubscription(artist.getId()));

        sub.setPlan(plan);
        sub.setStartDate(LocalDateTime.now());
        sub.setEndDate(LocalDateTime.now().plusDays(30));
        sub.setActive(true);
        sub.setPendingPlan(null);
        sub.setPendingReferenceId(null);
        subscriptionRepository.save(sub);
    }

    public PaymentInitiationResult initiateSubscriptionUpgrade(
            String email, SubscriptionPlan plan, String phoneNumber) {
        return initiateSubscriptionUpgrade(email, plan, phoneNumber, null, null);
    }

    /**
     * Pas de {@code @Transactional} ici : PaymentService doit positionner le
     * contexte d'organisation avant d'ouvrir sa transaction tenant.
     * Chaque tentative recoit un {@code pendingReferenceId} unique afin qu'un
     * renouvellement ou un second changement de forfait reste possible.
     */
    public PaymentInitiationResult initiateSubscriptionUpgrade(
            String email, SubscriptionPlan plan, String phoneNumber,
            String provider, String method) {
        if (plan == null || plan == SubscriptionPlan.FREE) {
            throw new IllegalArgumentException("Sélectionnez un forfait payant (PRO ou ELITE)");
        }
        Artist artist = artistRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouvé"));
        if (artist.getOrganizationId() == null) {
            throw new IllegalStateException("L'artiste " + artist.getSlug() + " n'a pas d'organisation kernel provisionnée");
        }

        UUID upgradeRefId = UUID.randomUUID();
        OrganizationContext.setOrganizationId(artist.getOrganizationId());
        try {
            tenantTransactionExecutor.execute(() -> {
                Subscription sub = subscriptionRepository.findByArtistId(artist.getId())
                        .orElseGet(() -> createDefaultSubscription(artist.getId()));
                sub.setPendingPlan(plan);
                sub.setPendingReferenceId(upgradeRefId);
                subscriptionRepository.save(sub);
            });
        } finally {
            OrganizationContext.clear();
        }

        var items = java.util.List.of(
                new com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.CheckoutItem(
                        "Abonnement YowPainter " + plan.name(),
                        "Forfait mensuel (30 jours)",
                        1,
                        plan.getPrice()
                )
        );

        return paymentService.initiatePayment(
                upgradeRefId,
                "SUBSCRIPTION",
                plan.getPrice(),
                artist.getSlug(),
                email,
                items,
                null,
                null
        );
    }

    @Transactional
    public SubscriptionPlan confirmUpgradeByReference(UUID referenceId, BigDecimal paidAmount) {
        Subscription sub = subscriptionRepository.findByPendingReferenceId(referenceId)
                .or(() -> subscriptionRepository.findByArtistId(referenceId))
                .orElse(null);

        SubscriptionPlan resolvedPlan = (sub != null && sub.getPendingPlan() != null)
                ? sub.getPendingPlan()
                : deducePlanFromAmount(paidAmount);

        if (sub == null) {
            sub = createDefaultSubscription(referenceId);
        }

        sub.setPlan(resolvedPlan);
        sub.setStartDate(LocalDateTime.now());
        sub.setEndDate(LocalDateTime.now().plusDays(30));
        sub.setActive(true);
        sub.setPendingPlan(null);
        sub.setPendingReferenceId(null);
        subscriptionRepository.save(sub);
        return resolvedPlan;
    }

    @Transactional
    public void confirmUpgrade(UUID artistId, SubscriptionPlan plan) {
        Subscription sub = subscriptionRepository.findByArtistId(artistId)
                .orElseGet(() -> createDefaultSubscription(artistId));

        sub.setPlan(plan);
        sub.setStartDate(LocalDateTime.now());
        sub.setEndDate(LocalDateTime.now().plusDays(30));
        sub.setActive(true);
        sub.setPendingPlan(null);
        sub.setPendingReferenceId(null);
        subscriptionRepository.save(sub);
    }

    @Transactional
    public void cancelSubscription(String email) {
        Artist artist = artistRepository.findByEmail(email).orElseThrow();
        subscriptionRepository.findByArtistId(artist.getId()).ifPresent(sub -> {
            sub.setActive(false);
            subscriptionRepository.save(sub);
        });
    }

    private SubscriptionPlan deducePlanFromAmount(BigDecimal amount) {
        if (amount != null) {
            if (amount.compareTo(new BigDecimal("25000")) >= 0) return SubscriptionPlan.ELITE;
            if (amount.compareTo(new BigDecimal("10000")) >= 0) return SubscriptionPlan.PRO;
        }
        return SubscriptionPlan.FREE;
    }
}
