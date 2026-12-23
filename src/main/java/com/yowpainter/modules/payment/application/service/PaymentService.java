package com.yowpainter.modules.payment.application.service;

import com.yowpainter.config.KernelProperties;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.application.service.EmailService;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.event.application.service.EventService;
import com.yowpainter.modules.notification.application.service.NotificationService;
import com.yowpainter.modules.payment.domain.model.WalletTransactionType;
import com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto.PaymentResponse;
import com.yowpainter.modules.shop.application.service.InvoiceService;
import com.yowpainter.modules.shop.application.service.ShopService;
import com.yowpainter.modules.shop.domain.model.OrderStatus;
import com.yowpainter.modules.shop.domain.model.Payment;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import com.yowpainter.modules.shop.domain.port.out.OrderRepositoryPort;
import com.yowpainter.modules.shop.domain.port.out.PaymentRepositoryPort;
import com.yowpainter.modules.subscription.application.service.SubscriptionService;
import com.yowpainter.modules.subscription.domain.model.SubscriptionPlan;
import com.yowpainter.shared.context.OrganizationContext;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.CheckoutItem;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.CreateRequest;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.CreatedResponse;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.SessionResponse;
import com.yowpainter.shared.kernel.adapter.dto.KernelCheckoutSessionDtos.WebhookPayload;
import com.yowpainter.shared.kernel.adapter.dto.KernelPaymentOrderResponseDto;
import com.yowpainter.shared.kernel.port.KernelCheckoutSessionPort;
import com.yowpainter.shared.kernel.port.KernelPaymentOrderPort;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PaymentService {

    private static final String CHECKOUT_CURRENCY = "XAF";
    private static final String CHECKOUT_PROVIDER = "YOWYOB_PAYMENT";
    private static final String CHECKOUT_METHOD = "WALLET";
    private static final int MAX_CHECKOUT_ITEMS = 50;
    private static final int MAX_ITEM_QUANTITY = 10_000;
    private static final Pattern IPV4_PATTERN = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");
    private static final Pattern UUID_PATTERN =
            Pattern.compile("([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})");

    private final PaymentRepositoryPort paymentRepository;
    private final AppUserRepositoryPort userRepository;
    private final ShopService shopService;
    private final EventService eventService;
    private final WalletService walletService;
    private final KernelCheckoutSessionPort kernelCheckoutSessionPort;
    private final KernelPaymentOrderPort kernelPaymentOrderPort;
    private final TenantTransactionExecutor tenantTransactionExecutor;
    private final KernelProperties kernelProperties;
    private final NotificationService notificationService;
    private final ArtistRepositoryPort artistRepository;
    private final EmailService emailService;
    private final SubscriptionService subscriptionService;
    private final InvoiceService invoiceService;
    private final OrderRepositoryPort orderRepository;

    public PaymentService(
            PaymentRepositoryPort paymentRepository,
            AppUserRepositoryPort userRepository,
            ShopService shopService,
            EventService eventService,
            WalletService walletService,
            KernelCheckoutSessionPort kernelCheckoutSessionPort,
            KernelPaymentOrderPort kernelPaymentOrderPort,
            TenantTransactionExecutor tenantTransactionExecutor,
            KernelProperties kernelProperties,
            NotificationService notificationService,
            ArtistRepositoryPort artistRepository,
            EmailService emailService,
            @Lazy SubscriptionService subscriptionService,
            InvoiceService invoiceService,
            OrderRepositoryPort orderRepository) {
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.shopService = shopService;
        this.eventService = eventService;
        this.walletService = walletService;
        this.kernelCheckoutSessionPort = kernelCheckoutSessionPort;
        this.kernelPaymentOrderPort = kernelPaymentOrderPort;
        this.tenantTransactionExecutor = tenantTransactionExecutor;
        this.kernelProperties = kernelProperties;
        this.notificationService = notificationService;
        this.artistRepository = artistRepository;
        this.emailService = emailService;
        this.subscriptionService = subscriptionService;
        this.invoiceService = invoiceService;
        this.orderRepository = orderRepository;
    }

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Value("${app.backend-url:http://localhost:8090}")
    private String backendUrl;

    @Value("${app.payment.platform-organization-id:}")
    private String platformOrganizationId;

    /**
     * Historique de paiements d'un acheteur, tous tenants confondus.
     */
    public List<PaymentResponse> getPaymentHistory(String email) {
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouve"));

        List<PaymentResponse> history = new ArrayList<>();
        for (Artist artist : artistRepository.findByStatus("ACTIVE")) {
            if (artist.getOrganizationId() == null) {
                continue;
            }
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                history.addAll(tenantTransactionExecutor.execute(
                        () -> paymentRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                                .map(this::mapToPaymentResponse)
                                .collect(Collectors.toList())));
            } catch (Exception ex) {
                log.error("Echec de lecture des paiements pour le tenant {}", artist.getOrganizationId(), ex);
            } finally {
                OrganizationContext.clear();
            }
        }
        history.sort((a, b) -> {
            if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
            if (a.getCreatedAt() == null) return 1;
            if (b.getCreatedAt() == null) return -1;
            return b.getCreatedAt().compareTo(a.getCreatedAt());
        });
        return history;
    }

    /**
     * Liste des paiements recus dans le tenant de l'artiste connecte.
     */
    public List<PaymentResponse> getReceivedPaymentsForArtist(Artist artist) {
        if (artist.getOrganizationId() == null) {
            return List.of();
        }
        OrganizationContext.setOrganizationId(artist.getOrganizationId());
        try {
            return tenantTransactionExecutor.execute(() ->
                    paymentRepository.findAllByOrderByCreatedAtDesc().stream()
                            .map(this::mapToPaymentResponse)
                            .collect(Collectors.toList()));
        } finally {
            OrganizationContext.clear();
        }
    }

    /**
     * Details d'un paiement retrouve par reference metier (avec controle d'acces).
     */
    public PaymentResponse getPaymentDetails(UUID referenceId, UUID currentUserId, boolean isAdmin) {
        Artist artist = locateArtistForPayment(referenceId)
                .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId));

        OrganizationContext.setOrganizationId(artist.getOrganizationId());
        try {
            Payment payment = tenantTransactionExecutor.execute(() -> paymentRepository.findByReferenceId(referenceId)
                    .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId)));
            if (!isAdmin && currentUserId != null
                    && !currentUserId.equals(payment.getUserId())
                    && !currentUserId.equals(artist.getId())) {
                throw new SecurityException("Ce paiement n'appartient pas a l'utilisateur courant");
            }
            return mapToPaymentResponse(payment);
        } finally {
            OrganizationContext.clear();
        }
    }

    /**
     * Details d'un paiement retrouve par identifiant de session Caisse Yowyob.
     */
    public PaymentResponse getPaymentDetailsBySessionId(UUID sessionId, UUID currentUserId, boolean isAdmin) {
        LocatedPayment located = locatePaymentByCheckoutSessionId(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la session: " + sessionId));

        if (!isAdmin && currentUserId != null
                && !currentUserId.equals(located.payment().getUserId())
                && !currentUserId.equals(located.artist().getId())) {
            throw new SecurityException("Ce paiement n'appartient pas a l'utilisateur courant");
        }
        return mapToPaymentResponse(located.payment());
    }

    /**
     * Audit multi-tenant pour les administrateurs : agrege tous les paiements
     * de tous les tenants actifs.
     */
    public List<PaymentResponse> getAllPlatformPayments() {
        List<PaymentResponse> all = new ArrayList<>();
        for (Artist artist : artistRepository.findAll()) {
            if (artist.getOrganizationId() == null) {
                continue;
            }
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                all.addAll(tenantTransactionExecutor.execute(() ->
                        paymentRepository.findAllByOrderByCreatedAtDesc().stream()
                                .map(this::mapToPaymentResponse)
                                .collect(Collectors.toList())));
            } catch (Exception ex) {
                log.debug("Audit paiements ignore pour tenant {}: {}", artist.getOrganizationId(), ex.getMessage());
            } finally {
                OrganizationContext.clear();
            }
        }
        all.sort((a, b) -> {
            if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
            if (a.getCreatedAt() == null) return 1;
            if (b.getCreatedAt() == null) return -1;
            return b.getCreatedAt().compareTo(a.getCreatedAt());
        });
        return all;
    }

    public PaymentInitiationResult initiatePayment(
            UUID referenceId, String referenceType, BigDecimal amount,
            String artistSlug, String userEmail, String phoneNumber) {
        return initiatePayment(referenceId, referenceType, amount, artistSlug, userEmail, List.of(), null, null);
    }

    public PaymentInitiationResult initiatePayment(
            UUID referenceId, String referenceType, BigDecimal amount,
            String artistSlug, String userEmail, String phoneNumber,
            String requestedProvider, String requestedMethod) {
        return initiatePayment(referenceId, referenceType, amount, artistSlug, userEmail, List.of(), null, null);
    }

    /**
     * Initie un encaissement via la Caisse Yowyob (Kernel Core —
     * {@code POST /api/payments/checkout-sessions}, authentification serveur-a-serveur
     * par cle d'API). L'acheteur regle ensuite sur YowYob Payment avec son portefeuille.
     */
    public PaymentInitiationResult initiatePayment(
            UUID referenceId,
            String referenceType,
            BigDecimal amount,
            String artistSlug,
            String userEmail,
            List<CheckoutItem> requestedItems,
            UUID merchantOrganizationIdOverride,
            UUID merchantAgencyId) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Montant de paiement invalide: " + amount);
        }
        BigDecimal normalizedAmount = normalizeAmount(amount);

        Artist artist = artistRepository.findBySlug(artistSlug)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouve pour le tenant: " + artistSlug));
        AppUser user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouve"));

        UUID tenantOrganizationId = artist.getOrganizationId();
        if (tenantOrganizationId == null) {
            throw new IllegalStateException("L'artiste " + artistSlug + " n'a pas d'organisation kernel provisionnee");
        }

        UUID merchantOrganizationId = merchantOrganizationIdOverride != null
                ? merchantOrganizationIdOverride
                : resolveMerchantOrganizationId(referenceType, artist);

        List<CheckoutItem> items = resolveCheckoutItems(requestedItems, referenceType, referenceId, normalizedAmount);
        String returnUrl = buildPublicReturnUrl(referenceId, referenceType);
        String webhookUrl = buildPublicWebhookUrl();

        OrganizationContext.setOrganizationId(tenantOrganizationId);
        try {
            // 1. Reserver ou reprendre la ligne locale avant l'appel kernel.
            Payment payment = tenantTransactionExecutor.execute(() -> {
                Payment existing = paymentRepository.findByReferenceId(referenceId).orElse(null);
                if (existing != null) {
                    if (existing.getStatus() == PaymentStatus.SUCCEEDED) {
                        throw new IllegalStateException("Ce paiement a deja ete regle");
                    }
                    boolean amountChanged = existing.getAmount() == null
                            || existing.getAmount().compareTo(normalizedAmount) != 0;
                    boolean shouldRotateReference = existing.getStatus() == PaymentStatus.FAILED
                            || existing.getCheckoutSessionId() == null
                            || amountChanged;
                    if (shouldRotateReference || existing.getIdempotencyKey() == null) {
                        existing.setIdempotencyKey(
                                existing.getCheckoutSessionId() == null && existing.getIdempotencyKey() != null
                                        && existing.getStatus() != PaymentStatus.FAILED && !amountChanged
                                        ? existing.getIdempotencyKey()
                                        : buildRetryReference(referenceType, referenceId));
                        existing.setCheckoutSessionId(null);
                        existing.setKernelOrderId(null);
                        existing.setProviderReference(null);
                        existing.setRedirectUrl(null);
                        existing.setFailureReason(null);
                    }
                    existing.setAmount(normalizedAmount);
                    existing.setCurrency(CHECKOUT_CURRENCY);
                    existing.setProvider(CHECKOUT_PROVIDER);
                    existing.setMethod(CHECKOUT_METHOD);
                    existing.setStatus(PaymentStatus.PENDING);
                    return paymentRepository.save(existing);
                }
                String initialReference = buildInitialReference(referenceType, referenceId);
                return paymentRepository.save(Payment.builder()
                        .userId(user.getId())
                        .referenceId(referenceId)
                        .referenceType(referenceType)
                        .amount(normalizedAmount)
                        .currency(CHECKOUT_CURRENCY)
                        .status(PaymentStatus.PENDING)
                        .tenantId(artistSlug)
                        .idempotencyKey(initialReference)
                        .provider(CHECKOUT_PROVIDER)
                        .method(CHECKOUT_METHOD)
                        .build());
            });

            String reference = payment.getIdempotencyKey();

            // 2. Creer (ou reprendre de maniere idempotente) la session de caisse cote Kernel.
            CreatedResponse created = kernelCheckoutSessionPort.createSession(
                    new CreateRequest(
                            merchantOrganizationId,
                            merchantAgencyId,
                            items,
                            CHECKOUT_CURRENCY,
                            reference,
                            returnUrl,
                            webhookUrl,
                            null
                    ),
                    null,
                    null
            );

            // Une session annulee ou expiree le reste : rotation automatique avec une nouvelle reference.
            if (created != null && created.session() != null && created.session().isCancelledOrExpired()) {
                String rotatedReference = buildRetryReference(referenceType, referenceId);
                log.info("Session {} deja {}, rotation vers nouvelle reference {}",
                        created.session().id(), created.session().status(), rotatedReference);
                reference = rotatedReference;
                String finalRef = rotatedReference;
                tenantTransactionExecutor.execute(() -> {
                    Payment toRotate = paymentRepository.findByReferenceId(referenceId).orElseThrow();
                    toRotate.setIdempotencyKey(finalRef);
                    toRotate.setCheckoutSessionId(null);
                    toRotate.setKernelOrderId(null);
                    toRotate.setRedirectUrl(null);
                    toRotate.setFailureReason(null);
                    paymentRepository.save(toRotate);
                });
                created = kernelCheckoutSessionPort.createSession(
                        new CreateRequest(
                                merchantOrganizationId,
                                merchantAgencyId,
                                items,
                                CHECKOUT_CURRENCY,
                                rotatedReference,
                                returnUrl,
                                webhookUrl,
                                null
                        ),
                        null,
                        null
                );
            }

            if (created == null || created.session() == null || created.session().id() == null) {
                throw new IllegalStateException("Le Kernel n'a pas renvoye de session de paiement valide");
            }

            SessionResponse session = created.session();
            String checkoutUrl = created.checkoutUrl();
            String finalReference = reference;

            // 3. Rattacher la session Caisse Yowyob a la ligne locale.
            UUID paymentId = payment.getId();
            tenantTransactionExecutor.execute(() -> {
                Payment toUpdate = paymentRepository.findByReferenceId(referenceId).orElseThrow();
                toUpdate.setCheckoutSessionId(session.id());
                toUpdate.setKernelOrderId(session.id().toString());
                toUpdate.setIdempotencyKey(finalReference);
                toUpdate.setRedirectUrl(checkoutUrl);
                toUpdate.setProvider(CHECKOUT_PROVIDER);
                toUpdate.setMethod(CHECKOUT_METHOD);
                if (session.isCancelledOrExpired()) {
                    toUpdate.setStatus(PaymentStatus.FAILED);
                    toUpdate.setFailureReason("Session " + session.status());
                }
                paymentRepository.save(toUpdate);
            });

            log.info("Session Caisse Yowyob {} creee pour {} {} (montant {} {}, merchantOrg={}, ref={})",
                    session.id(), referenceType, referenceId, normalizedAmount, CHECKOUT_CURRENCY,
                    merchantOrganizationId, finalReference);

            if (session.isPaid()) {
                String txRef = session.transactionId() != null ? session.transactionId().toString() : session.id().toString();
                processSuccessfulPayment(txRef, referenceId.toString());
            }

            return new PaymentInitiationResult(
                    paymentId,
                    referenceId,
                    session.id(),
                    session.id().toString(),
                    session.status(),
                    checkoutUrl,
                    finalReference,
                    session.expiresAt()
            );
        } finally {
            OrganizationContext.clear();
        }
    }

    /**
     * Traite un rappel webhook envoye par le Kernel sur {@code webhookUrl}.
     * Le corps n'etant pas signe, on ne fait jamais confiance au statut recu :
     * on relit systematiquement la session via {@code GET /api/payments/checkout-sessions/{id}}.
     */
    public PaymentStatus handleCheckoutWebhook(WebhookPayload payload) {
        if (payload == null) {
            throw new IllegalArgumentException("Payload webhook vide");
        }
        Optional<LocatedPayment> located = Optional.empty();
        if (payload.sessionId() != null) {
            located = locatePaymentByCheckoutSessionId(payload.sessionId());
        }
        if (located.isEmpty() && payload.reference() != null && !payload.reference().isBlank()) {
            Optional<UUID> refUuid = extractReferenceUuid(payload.reference());
            if (refUuid.isPresent()) {
                located = locateArtistForPayment(refUuid.get()).flatMap(artist -> {
                    OrganizationContext.setOrganizationId(artist.getOrganizationId());
                    try {
                        return tenantTransactionExecutor.execute(() -> paymentRepository.findByReferenceId(refUuid.get()))
                                .map(p -> new LocatedPayment(artist, p));
                    } finally {
                        OrganizationContext.clear();
                    }
                });
            }
        }
        if (located.isEmpty()) {
            log.warn("Webhook checkout ignore : aucun paiement local pour sessionId={} reference={}",
                    payload.sessionId(), payload.reference());
            return null;
        }
        return refreshAndProcess(located.get().payment().getReferenceId(), null);
    }

    /**
     * Reinterroge le kernel pour une session de caisse donnee (par sessionId) et applique son issue.
     */
    public PaymentStatus refreshAndProcessBySessionId(UUID sessionId, UUID expectedUserId) {
        LocatedPayment located = locatePaymentByCheckoutSessionId(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la session: " + sessionId));
        return refreshAndProcess(located.payment().getReferenceId(), expectedUserId);
    }

    /**
     * Reinterroge le kernel pour un paiement donne et applique son issue apres verification stricte.
     */
    public PaymentStatus refreshAndProcess(UUID referenceId, UUID expectedUserId) {
        Artist artist = locateArtistForPayment(referenceId)
                .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId));
        UUID organizationId = artist.getOrganizationId();

        Payment payment;
        OrganizationContext.setOrganizationId(organizationId);
        try {
            payment = tenantTransactionExecutor.execute(() -> paymentRepository.findByReferenceId(referenceId)
                    .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId)));
        } finally {
            OrganizationContext.clear();
        }

        if (expectedUserId != null
                && !expectedUserId.equals(payment.getUserId())
                && !expectedUserId.equals(artist.getId())) {
            throw new SecurityException("Ce paiement n'appartient pas a l'utilisateur courant");
        }
        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            return PaymentStatus.SUCCEEDED;
        }
        if (payment.getStatus() == PaymentStatus.FAILED) {
            return PaymentStatus.FAILED;
        }

        // Flux principal : Caisse Yowyob (GET /api/payments/checkout-sessions/{id})
        if (payment.getCheckoutSessionId() != null) {
            SessionResponse session;
            try {
                session = kernelCheckoutSessionPort.getSession(payment.getCheckoutSessionId(), null, null);
            } catch (Exception ex) {
                log.warn("Lecture session checkout {} impossible pour {} : {}",
                        payment.getCheckoutSessionId(), referenceId, ex.getMessage());
                return PaymentStatus.PENDING;
            }
            if (session == null) {
                return PaymentStatus.PENDING;
            }
            if (session.isPaid()) {
                if (!matchesExpectedCheckoutSession(payment, artist, session)) {
                    log.error("Session {} PAID mais parametres divergents pour {}. Rejet.",
                            session.id(), referenceId);
                    processFailedPayment(session.id().toString(), referenceId.toString(), "VERIFICATION_FAILED");
                    return PaymentStatus.FAILED;
                }
                String txRef = session.transactionId() != null
                        ? session.transactionId().toString()
                        : session.id().toString();
                fulfillVerifiedPayment(artist, payment, txRef);
                return PaymentStatus.SUCCEEDED;
            }
            if (session.isCancelledOrExpired()) {
                processFailedPayment(session.id().toString(), referenceId.toString(), session.status());
                return PaymentStatus.FAILED;
            }
            return PaymentStatus.PENDING;
        }

        // Fallback retrocompatible pour d'anciens paiements crees via /api/payments/orders
        if (payment.getKernelOrderId() == null) {
            return PaymentStatus.PENDING;
        }

        KernelPaymentOrderResponseDto order;
        try {
            order = kernelPaymentOrderPort.refreshPayment(payment.getKernelOrderId(), organizationId);
        } catch (Exception ex) {
            log.warn("Refresh kernel impossible pour {} : {}", referenceId, ex.getMessage());
            return PaymentStatus.PENDING;
        }

        if (order.isSucceeded()) {
            processSuccessfulPayment(order.providerReference(), referenceId.toString());
            return PaymentStatus.SUCCEEDED;
        }
        if (order.isFailed()) {
            processFailedPayment(order.providerReference(), referenceId.toString(), order.status());
            return PaymentStatus.FAILED;
        }
        return PaymentStatus.PENDING;
    }

    /**
     * Traite l'issue favorable d'un paiement apres confirmation aupres du kernel.
     */
    public void processSuccessfulPayment(String providerReference, String externalReference) {
        UUID referenceId = UUID.fromString(externalReference);

        log.info("Processing successful payment for reference: {}", referenceId);

        Artist artist = locateArtistForPayment(referenceId)
                .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId));
        UUID organizationId = artist.getOrganizationId();

        OrganizationContext.setOrganizationId(organizationId);
        Payment payment;
        try {
            payment = tenantTransactionExecutor.execute(() -> paymentRepository.findByReferenceId(referenceId)
                    .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId)));
        } finally {
            OrganizationContext.clear();
        }

        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            log.warn("Payment already processed for reference: {}", referenceId);
            return;
        }

        if (!verifyPaymentWithKernel(payment, artist)) {
            log.error("Payment verification failed for reference: {}. Possible fraud attempt.", referenceId);
            OrganizationContext.setOrganizationId(organizationId);
            try {
                markPaymentFailed(referenceId, providerReference, "VERIFICATION_FAILED");
            } finally {
                OrganizationContext.clear();
            }
            return;
        }

        fulfillVerifiedPayment(artist, payment, providerReference);
    }

    private void fulfillVerifiedPayment(Artist artist, Payment payment, String providerReference) {
        UUID referenceId = payment.getReferenceId();
        UUID organizationId = artist.getOrganizationId();

        OrganizationContext.setOrganizationId(organizationId);
        try {
            Payment fresh = tenantTransactionExecutor.execute(() -> paymentRepository.findByReferenceId(referenceId)
                    .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId)));
            if (fresh.getStatus() == PaymentStatus.SUCCEEDED) {
                log.warn("Payment already processed for reference: {}", referenceId);
                return;
            }

            tenantTransactionExecutor.execute(() -> {
                Payment toUpdate = paymentRepository.findByReferenceId(referenceId).orElseThrow();
                toUpdate.setStatus(PaymentStatus.SUCCEEDED);
                toUpdate.setProviderReference(providerReference);
                toUpdate.setFailureReason(null);
                paymentRepository.save(toUpdate);
            });

            AppUser user = userRepository.findById(fresh.getUserId())
                    .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouve"));

            String referenceType = fresh.getReferenceType();
            String shortRef = referenceId.toString().substring(0, 8);

            if ("ORDER".equals(referenceType) || "RESERVATION".equals(referenceType)) {
                if ("ORDER".equals(referenceType)) {
                    shopService.updateOrderStatus(referenceId, OrderStatus.PAID);

                    try {
                        tenantTransactionExecutor.execute(() -> {
                            var orderOpt = orderRepository.findById(referenceId);
                            if (orderOpt.isEmpty()) {
                                return;
                            }
                            var invoice = invoiceService.createInvoice(orderOpt.get());
                            invoiceService.markAsPaid(invoice);
                            Payment toUpdate = paymentRepository.findByReferenceId(referenceId).orElseThrow();
                            toUpdate.setInvoiceId(invoice.getId());
                            paymentRepository.save(toUpdate);
                            log.info("Successfully created and paid invoice {} for order {}", invoice.getInvoiceNumber(), referenceId);
                        });
                    } catch (Exception ex) {
                        log.error("Failed to generate and mark paid invoice for order {}: {}", referenceId, ex.getMessage(), ex);
                    }

                    notificationService.createNotification(fresh.getUserId(), "Votre commande #" + shortRef + " a été payée avec succès !");
                    emailService.sendPaymentConfirmation(user.getEmail(), shortRef, fresh.getAmount());
                } else {
                    eventService.confirmPaidReservation(referenceId);
                    notificationService.createNotification(fresh.getUserId(), "Votre réservation #" + shortRef + " a été confirmée !");
                    emailService.sendPaymentConfirmation(user.getEmail(), "Réservation #" + shortRef, fresh.getAmount());
                }

                // Calcul de la commission dynamique basée sur l'abonnement actif (miroir local dashboard)
                var sub = subscriptionService.getSubscriptionForArtist(artist.getEmail());
                boolean subValid = sub != null && sub.isActive()
                        && (sub.getEndDate() == null || !sub.getEndDate().isBefore(LocalDateTime.now()));
                BigDecimal rate = subValid && sub.getPlan() != null
                        ? sub.getPlan().getCommissionRate()
                        : SubscriptionPlan.FREE.getCommissionRate();
                BigDecimal commission = fresh.getAmount().multiply(rate);
                BigDecimal netAmount = fresh.getAmount().subtract(commission);

                walletService.creditWallet(
                        artist,
                        netAmount,
                        WalletTransactionType.SALE,
                        fresh.getId(),
                        "Vente " + ("ORDER".equals(referenceType) ? "oeuvre" : "billet") + " #" + shortRef
                );

                notificationService.createNotification(
                        artist.getId(),
                        "Nouvelle vente ! Vous avez reçu " + netAmount + " " + fresh.getCurrency()
                                + " (net) pour #" + shortRef);
                emailService.sendNewSaleNotification(artist.getEmail(), shortRef, netAmount);

            } else if ("SUBSCRIPTION".equals(referenceType)) {
                SubscriptionPlan plan = subscriptionService.confirmUpgradeByReference(referenceId, fresh.getAmount());
                notificationService.createNotification(fresh.getUserId(), "Votre abonnement " + plan.name() + " a été activé avec succès !");
                emailService.sendPaymentConfirmation(user.getEmail(), "Abonnement " + plan.name(), fresh.getAmount());
            }
        } finally {
            OrganizationContext.clear();
        }
    }

    public void processFailedPayment(String providerReference, String externalReference, String status) {
        UUID referenceId = UUID.fromString(externalReference);
        log.warn("Processing failed payment for reference: {} with status: {}", referenceId, status);

        Artist artist = locateArtistForPayment(referenceId)
                .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId));

        OrganizationContext.setOrganizationId(artist.getOrganizationId());
        try {
            markPaymentFailed(referenceId, providerReference, status);
        } finally {
            OrganizationContext.clear();
        }
    }

    private void markPaymentFailed(UUID referenceId, String providerReference, String status) {
        Payment payment = tenantTransactionExecutor.execute(() -> {
            Payment toUpdate = paymentRepository.findByReferenceId(referenceId)
                    .orElseThrow(() -> new IllegalArgumentException("Paiement non trouve pour la reference: " + referenceId));
            if (toUpdate.getStatus() == PaymentStatus.SUCCEEDED) {
                return null;
            }
            toUpdate.setStatus(PaymentStatus.FAILED);
            toUpdate.setProviderReference(providerReference);
            toUpdate.setFailureReason(status);
            return paymentRepository.save(toUpdate);
        });

        if (payment == null) {
            log.warn("Attempt to fail an already SUCCEEDED payment: {}", referenceId);
            return;
        }

        String label = switch (payment.getReferenceType()) {
            case "ORDER" -> "commande";
            case "SUBSCRIPTION" -> "abonnement";
            default -> "réservation";
        };
        notificationService.createNotification(payment.getUserId(),
                "Le paiement pour votre " + label + " a échoué. (" + status + ")");
    }

    private boolean verifyPaymentWithKernel(Payment payment, Artist artist) {
        if (payment.getCheckoutSessionId() != null) {
            try {
                SessionResponse session = kernelCheckoutSessionPort.getSession(
                        payment.getCheckoutSessionId(), null, null);
                if (session == null || !session.isPaid()) {
                    log.warn("Session checkout {} non payee (statut kernel: {}).",
                            payment.getCheckoutSessionId(), session != null ? session.status() : "null");
                    return false;
                }
                return matchesExpectedCheckoutSession(payment, artist, session);
            } catch (Exception ex) {
                log.error("Verification session checkout impossible pour {} : {}. Rejet.",
                        payment.getId(), ex.getMessage());
                return false;
            }
        }

        // Legacy fallback (/api/payments/orders)
        if (payment.getKernelOrderId() == null) {
            log.error("Paiement {} sans session/ordre kernel associe : verification impossible, rejet.", payment.getId());
            return false;
        }
        try {
            KernelPaymentOrderResponseDto order = kernelPaymentOrderPort.refreshPayment(
                    payment.getKernelOrderId(),
                    artist.getOrganizationId());

            if (!order.isSucceeded()) {
                log.warn("Le kernel ne confirme pas le paiement {} (statut kernel: {}).",
                        payment.getId(), order.status());
                return false;
            }
            if (order.amount() == null || order.amount().compareTo(payment.getAmount()) != 0) {
                log.error("Montant divergent pour le paiement {} : local={} kernel={}. Rejet.",
                        payment.getId(), payment.getAmount(), order.amount());
                return false;
            }
            if (order.currency() != null && !order.currency().equalsIgnoreCase(payment.getCurrency())) {
                log.error("Devise divergente pour le paiement {} : local={} kernel={}. Rejet.",
                        payment.getId(), payment.getCurrency(), order.currency());
                return false;
            }
            return true;
        } catch (Exception ex) {
            log.error("Verification kernel impossible pour le paiement {} : {}. Rejet.",
                    payment.getId(), ex.getMessage());
            return false;
        }
    }

    /**
     * Verification stricte imposee par la section 4 de la specification Caisse Yowyob :
     * status == PAID, amount, currency, reference et merchantOrganizationId doivent correspondre.
     */
    private boolean matchesExpectedCheckoutSession(Payment payment, Artist artist, SessionResponse session) {
        if (session.amount() == null || session.amount().compareTo(payment.getAmount()) != 0) {
            log.error("Montant divergent pour session {} : local={} kernel={}. Rejet.",
                    session.id(), payment.getAmount(), session.amount());
            return false;
        }
        if (session.currency() == null || !session.currency().equalsIgnoreCase(payment.getCurrency())) {
            log.error("Devise divergente pour session {} : local={} kernel={}. Rejet.",
                    session.id(), payment.getCurrency(), session.currency());
            return false;
        }
        if (payment.getIdempotencyKey() != null
                && !Objects.equals(session.reference(), payment.getIdempotencyKey())) {
            log.error("Reference divergente pour session {} : local={} kernel={}. Rejet.",
                    session.id(), payment.getIdempotencyKey(), session.reference());
            return false;
        }
        UUID expectedMerchantOrgId = resolveMerchantOrganizationId(payment.getReferenceType(), artist);
        if (expectedMerchantOrgId != null
                && !expectedMerchantOrgId.equals(session.merchantOrganizationId())) {
            log.error("merchantOrganizationId divergent pour session {} : attendu={} kernel={}. Rejet.",
                    session.id(), expectedMerchantOrgId, session.merchantOrganizationId());
            return false;
        }
        return true;
    }

    private UUID resolveMerchantOrganizationId(String referenceType, Artist artist) {
        if ("SUBSCRIPTION".equalsIgnoreCase(referenceType)
                && platformOrganizationId != null && !platformOrganizationId.isBlank()) {
            try {
                return UUID.fromString(platformOrganizationId.trim());
            } catch (IllegalArgumentException ex) {
                log.warn("KSM_KERNEL_PLATFORM_ORGANIZATION_ID invalide ('{}'), fallback sur l'organisation artiste",
                        platformOrganizationId);
            }
        }
        return artist.getOrganizationId();
    }

    private List<CheckoutItem> resolveCheckoutItems(
            List<CheckoutItem> requestedItems,
            String referenceType,
            UUID referenceId,
            BigDecimal expectedTotal) {
        if (requestedItems != null && !requestedItems.isEmpty() && requestedItems.size() <= MAX_CHECKOUT_ITEMS) {
            List<CheckoutItem> sanitized = new ArrayList<>();
            BigDecimal sum = BigDecimal.ZERO;
            boolean valid = true;
            for (CheckoutItem item : requestedItems) {
                if (item == null || item.label() == null || item.label().isBlank()
                        || item.quantity() == null || item.quantity() < 1 || item.quantity() > MAX_ITEM_QUANTITY
                        || item.unitAmount() == null || item.unitAmount().compareTo(BigDecimal.ZERO) <= 0) {
                    valid = false;
                    break;
                }
                BigDecimal unit = normalizeAmount(item.unitAmount());
                String desc = (item.description() != null && !item.description().isBlank())
                        ? item.description().trim()
                        : null;
                sanitized.add(new CheckoutItem(item.label().trim(), desc, item.quantity(), unit));
                sum = sum.add(unit.multiply(BigDecimal.valueOf(item.quantity())));
            }
            if (valid && sum.compareTo(expectedTotal) == 0) {
                return sanitized;
            }
        }
        return List.of(new CheckoutItem(buildDescription(referenceType, referenceId), null, 1, expectedTotal));
    }

    private BigDecimal normalizeAmount(BigDecimal value) {
        BigDecimal scaled = value.setScale(2, RoundingMode.HALF_UP);
        return scaled.stripTrailingZeros().scale() <= 0
                ? scaled.setScale(0, RoundingMode.HALF_UP)
                : scaled;
    }

    private String buildInitialReference(String referenceType, UUID referenceId) {
        return "yowpainter-" + referenceType.toLowerCase() + "-" + referenceId;
    }

    private String buildRetryReference(String referenceType, UUID referenceId) {
        return "yowpainter-" + referenceType.toLowerCase() + "-" + referenceId + "-" + System.currentTimeMillis();
    }

    private String buildDescription(String referenceType, UUID referenceId) {
        String shortRef = referenceId.toString().substring(0, 8);
        return switch (referenceType) {
            case "ORDER" -> "Commande YowPainter #" + shortRef;
            case "RESERVATION" -> "Reservation YowPainter #" + shortRef;
            case "SUBSCRIPTION" -> "Abonnement YowPainter #" + shortRef;
            default -> "Paiement YowPainter #" + shortRef;
        };
    }

    private String buildPublicReturnUrl(UUID referenceId, String referenceType) {
        if (!isPublicHttpsUrl(frontendUrl)) {
            return null;
        }
        return stripTrailingSlash(frontendUrl) + "/payment/return?ref=" + referenceId + "&type=" + referenceType;
    }

    private String buildPublicWebhookUrl() {
        if (!isPublicHttpsUrl(backendUrl)) {
            return null;
        }
        return stripTrailingSlash(backendUrl) + "/api/payment/webhook";
    }

    static boolean isPublicHttpsUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(rawUrl.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                return false;
            }
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return false;
            }
            String lower = host.toLowerCase();
            if ("localhost".equals(lower)
                    || lower.endsWith(".local")
                    || lower.endsWith(".internal")
                    || !lower.contains(".")
                    || lower.contains(":")
                    || IPV4_PATTERN.matcher(lower).matches()) {
                return false;
            }
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private String stripTrailingSlash(String url) {
        String trimmed = url.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private Optional<UUID> extractReferenceUuid(String reference) {
        if (reference == null || reference.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = UUID_PATTERN.matcher(reference);
        if (matcher.find()) {
            try {
                return Optional.of(UUID.fromString(matcher.group(1)));
            } catch (IllegalArgumentException ignored) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private record LocatedPayment(Artist artist, Payment payment) {}

    private Optional<LocatedPayment> locatePaymentByCheckoutSessionId(UUID sessionId) {
        for (Artist artist : artistRepository.findByStatus("ACTIVE")) {
            if (artist.getOrganizationId() == null) {
                continue;
            }
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                Optional<Payment> found = tenantTransactionExecutor.execute(
                        () -> paymentRepository.findByCheckoutSessionId(sessionId));
                if (found.isPresent()) {
                    return Optional.of(new LocatedPayment(artist, found.get()));
                }
            } catch (Exception ex) {
                log.debug("Tenant {} ignore pendant la recherche de session {}: {}",
                        artist.getOrganizationId(), sessionId, ex.getMessage());
            } finally {
                OrganizationContext.clear();
            }
        }
        return Optional.empty();
    }

    private Optional<Artist> locateArtistForPayment(UUID referenceId) {
        for (Artist artist : artistRepository.findByStatus("ACTIVE")) {
            if (artist.getOrganizationId() == null) {
                continue;
            }
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                boolean found = tenantTransactionExecutor.execute(
                        () -> paymentRepository.findByReferenceId(referenceId).isPresent());
                if (found) {
                    return Optional.of(artist);
                }
            } catch (Exception ex) {
                log.debug("Tenant {} ignore pendant la recherche du paiement {}: {}",
                        artist.getOrganizationId(), referenceId, ex.getMessage());
            } finally {
                OrganizationContext.clear();
            }
        }
        return Optional.empty();
    }

    private PaymentResponse mapToPaymentResponse(Payment payment) {
        String payerEmail = null;
        if (payment.getUserId() != null) {
            payerEmail = userRepository.findById(payment.getUserId())
                    .map(AppUser::getEmail)
                    .orElse(null);
        }
        return PaymentResponse.builder()
                .id(payment.getId())
                .userId(payment.getUserId())
                .payerEmail(payerEmail)
                .referenceId(payment.getReferenceId())
                .referenceType(payment.getReferenceType())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .checkoutSessionId(payment.getCheckoutSessionId())
                .kernelOrderId(payment.getKernelOrderId())
                .provider(payment.getProvider())
                .method(payment.getMethod())
                .providerReference(payment.getProviderReference())
                .checkoutUrl(payment.getRedirectUrl())
                .redirectUrl(payment.getRedirectUrl())
                .phoneNumber(payment.getPhoneNumber())
                .tenantId(payment.getTenantId())
                .invoiceId(payment.getInvoiceId())
                .failureReason(payment.getFailureReason())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}
