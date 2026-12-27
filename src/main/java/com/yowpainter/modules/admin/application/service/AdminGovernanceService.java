package com.yowpainter.modules.admin.application.service;

import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.BusinessActorGovernanceResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.OrganizationGovernanceResponse;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.shared.context.RequestContext;
import com.yowpainter.shared.kernel.KernelClientException;
import com.yowpainter.shared.kernel.port.KernelGovernancePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Gouvernance admin du nouveau pipeline : l'admin YowPainter approuve / rejette les
 * <strong>Business Actors</strong> puis les <strong>organisations</strong> via la gouvernance kernel
 * ({@code /api/administration/governance/*}). Le JWT de l'admin connecté est relayé (aucun
 * compte technique, aucun MFA côté YowPainter).
 * <p>Chaque décision met à jour le statut local de l'artiste correspondant et déclenche, à
 * l'approbation de l'organisation, la migration du schéma tenant et la création du wallet.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminGovernanceService {

    private static final String DEFAULT_BA_PENDING_STATUS = "PENDING_REVIEW";

    private final KernelGovernancePort governancePort;
    private final ArtistRepositoryPort artistRepository;
    private final com.yowpainter.shared.tenant.TenantMigrationService tenantMigrationService;
    private final com.yowpainter.modules.payment.application.service.WalletService walletService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.yowpainter.modules.search.application.service.YowYobSearchSyncService searchSyncService;

    // ─────────────────────────  Business Actors  ─────────────────────────

    public List<BusinessActorGovernanceResponse> listBusinessActors(String status) {
        String effective = status == null || status.isBlank() ? DEFAULT_BA_PENDING_STATUS : status;
        try {
            return governancePort.listBusinessActors(effective).stream()
                    .map(this::toBaResponse)
                    .toList();
        } catch (KernelClientException ex) {
            throw translate(ex);
        }
    }

    @Transactional
    public BusinessActorGovernanceResponse approveBusinessActor(UUID businessActorId, String reason) {
        return governBusinessActor(businessActorId, KernelGovernancePort.ACTION_APPROVE, reason,
                ArtistRegistrationStatus.BA_APPROVED);
    }

    @Transactional
    public BusinessActorGovernanceResponse rejectBusinessActor(UUID businessActorId, String reason) {
        return governBusinessActor(businessActorId, KernelGovernancePort.ACTION_REJECT, reason,
                ArtistRegistrationStatus.REJECTED);
    }

    private BusinessActorGovernanceResponse governBusinessActor(
            UUID businessActorId, String action, String reason, String newLocalStatus) {
        try {
            KernelGovernancePort.GovernedBusinessActor result =
                    governancePort.governBusinessActor(businessActorId, action, reason);
            Artist artist = artistRepository.findByKernelActorId(businessActorId).orElse(null);
            if (artist != null) {
                artist.setStatus(newLocalStatus);
                artistRepository.save(artist);
                log.info("[governance] BA {} -> {} (artiste={})", businessActorId, newLocalStatus, artist.getEmail());
            }
            return toBaResponse(result, artist);
        } catch (KernelClientException ex) {
            throw translate(ex);
        }
    }

    // ─────────────────────────  Organisations  ─────────────────────────

    public List<OrganizationGovernanceResponse> listOrganizations(String status) {
        try {
            return governancePort.listOrganizations(status).stream()
                    .map(this::toOrgResponse)
                    .toList();
        } catch (KernelClientException ex) {
            throw translate(ex);
        }
    }

    @Transactional
    public OrganizationGovernanceResponse approveOrganization(UUID organizationId, String reason) {
        try {
            KernelGovernancePort.GovernedOrganization result =
                    governancePort.governOrganization(organizationId, KernelGovernancePort.ACTION_APPROVE, reason);
            Artist artist = artistRepository.findByOrganizationId(organizationId).orElse(null);
            if (artist != null) {
                artist.setStatus(ArtistRegistrationStatus.ACTIVE);
                artistRepository.save(artist);
                runTenantMigrationSafely(organizationId, artist.getEmail());
                createWalletSafely(artist);
                if (searchSyncService != null) {
                    searchSyncService.syncArtist(artist);
                }
                log.info("[governance] ORG {} approuvee -> ACTIVE (artiste={})", organizationId, artist.getEmail());
            }
            return toOrgResponse(result, artist);
        } catch (KernelClientException ex) {
            throw translate(ex);
        }
    }

    @Transactional
    public OrganizationGovernanceResponse rejectOrganization(UUID organizationId, String reason) {
        try {
            KernelGovernancePort.GovernedOrganization result =
                    governancePort.governOrganization(organizationId, KernelGovernancePort.ACTION_REJECT, reason);
            Artist artist = artistRepository.findByOrganizationId(organizationId).orElse(null);
            if (artist != null) {
                artist.setStatus(ArtistRegistrationStatus.REJECTED);
                artistRepository.save(artist);
                if (searchSyncService != null) {
                    searchSyncService.syncArtist(artist);
                }
            }
            return toOrgResponse(result, artist);
        } catch (KernelClientException ex) {
            throw translate(ex);
        }
    }

    // ─────────────────────────  Effets de bord post-approbation  ─────────────────────────

    private void runTenantMigrationSafely(UUID organizationId, String artistEmail) {
        try {
            tenantMigrationService.migrateTenant(organizationId);
        } catch (Exception ex) {
            log.error("Migration tenant ignoree apres approbation org de {} ({}): {}",
                    artistEmail, organizationId, ex.getMessage());
        }
    }

    private void createWalletSafely(Artist artist) {
        try {
            walletService.createBlockchainWallet(artist, RequestContext.accessToken());
        } catch (Exception ex) {
            log.error("Creation wallet blockchain ignoree pour {}: {}", artist.getEmail(), ex.getMessage());
        }
    }

    // ─────────────────────────  Mapping  ─────────────────────────

    private BusinessActorGovernanceResponse toBaResponse(KernelGovernancePort.GovernedBusinessActor ba) {
        return toBaResponse(ba, artistRepository.findByKernelActorId(ba.id()).orElse(null));
    }

    private BusinessActorGovernanceResponse toBaResponse(
            KernelGovernancePort.GovernedBusinessActor ba, Artist artist) {
        return BusinessActorGovernanceResponse.builder()
                .businessActorId(ba.id())
                .actorId(ba.actorId())
                .code(ba.code())
                .name(ba.name())
                .governanceStatus(ba.governanceStatus())
                .niu(ba.niu())
                .tradeRegistryNumber(ba.tradeRegistryNumber())
                .artistEmail(artist != null ? artist.getEmail() : null)
                .localStatus(artist != null ? artist.getStatus() : null)
                .build();
    }

    private OrganizationGovernanceResponse toOrgResponse(KernelGovernancePort.GovernedOrganization org) {
        return toOrgResponse(org, artistRepository.findByOrganizationId(org.id()).orElse(null));
    }

    private OrganizationGovernanceResponse toOrgResponse(
            KernelGovernancePort.GovernedOrganization org, Artist artist) {
        return OrganizationGovernanceResponse.builder()
                .organizationId(org.id())
                .businessActorId(org.businessActorId())
                .code(org.code())
                .shortName(org.shortName())
                .longName(org.longName())
                .status(org.status())
                .artistEmail(artist != null ? artist.getEmail() : null)
                .localStatus(artist != null ? artist.getStatus() : null)
                .build();
    }

    /** Traduit les erreurs kernel en messages métier explicites (401/403/404/409/MFA/réseau). */
    private RuntimeException translate(KernelClientException ex) {
        Integer code = ex.statusCode() != null ? ex.statusCode().value() : null;
        String errorCode = ex.errorCode();
        if ("MFA_REQUIRED".equalsIgnoreCase(errorCode) || "AUTH_MFA_REQUIRED".equalsIgnoreCase(errorCode)) {
            return new IllegalStateException("MFA_REQUIRED : votre session admin requiert une validation MFA cote kernel.");
        }
        if (code != null) {
            return switch (code) {
                case 401 -> new IllegalStateException("AUTH_UNAUTHORIZED : session admin expiree, reconnectez-vous.");
                case 403 -> new IllegalStateException("AUTH_FORBIDDEN : droits de gouvernance insuffisants sur le kernel.");
                case 404 -> new IllegalStateException("NOT_FOUND : ressource kernel introuvable.");
                case 409 -> new IllegalStateException("CONFLICT : etat de gouvernance incoherent (deja traite ?).");
                default -> code >= 500
                        ? new IllegalStateException("KERNEL_UNAVAILABLE : le kernel est indisponible (5xx).")
                        : new IllegalStateException(ex.getMessage() != null ? ex.getMessage() : "Echec de la gouvernance kernel.");
            };
        }
        return new IllegalStateException(ex.getMessage() != null ? ex.getMessage() : "NETWORK_ERROR : kernel injoignable.");
    }
}
