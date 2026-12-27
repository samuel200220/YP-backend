package com.yowpainter.modules.artist.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.BecomeBusinessActorRequest;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.CreateArtistOrganizationRequest;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ProvisioningStatusResponse;
import com.yowpainter.shared.context.RequestContext;
import com.yowpainter.shared.kernel.KernelClientException;
import com.yowpainter.shared.kernel.port.KernelActorPort;
import com.yowpainter.shared.kernel.port.KernelOrganizationPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Auto-service du parcours de provisioning de l'artiste (nouveau pipeline KSM).
 * <p>
 * L'artiste pilote lui-même les étapes qui lui reviennent : « Devenir Business Actor »
 * puis « Créer mon organisation ». Chaque appel est <strong>relayé</strong> au kernel avec le
 * JWT de l'artiste (contexte ambiant). L'admin n'intervient que pour approuver (gouvernance).
 * </p>
 * <p><strong>Idempotence :</strong> un artiste ne peut créer qu'un seul Business Actor et qu'une
 * seule organisation ; les états sont verrouillés localement ({@code kernelActorId},
 * {@code organizationId}) pour empêcher les doublons.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ArtistProvisioningService {

    private final ArtistRepositoryPort artistRepository;
    private final KernelActorPort kernelActorPort;
    private final KernelOrganizationPort kernelOrganizationPort;

    // ─────────────────────────  Étape « Devenir Business Actor »  ─────────────────────────

    @Transactional
    public ProvisioningStatusResponse submitBusinessActor(Artist artist, BecomeBusinessActorRequest form) {
        // Idempotence : un seul Business Actor par artiste.
        if (artist.getKernelActorId() != null
                && !ArtistRegistrationStatus.canSubmitBusinessActor(artist.getStatus())) {
            throw new IllegalStateException(
                    "Un profil Business Actor est deja soumis pour ce compte (statut: " + artist.getStatus() + ").");
        }
        if (!ArtistRegistrationStatus.canSubmitBusinessActor(artist.getStatus())
                && !ArtistRegistrationStatus.EMAIL_VERIFIED.equalsIgnoreCase(artist.getStatus())) {
            throw new IllegalStateException(
                    "Verifiez d'abord votre e-mail avant de devenir Business Actor (statut: " + artist.getStatus() + ").");
        }

        String token = requireCallerToken();
        try {
            KernelActorPort.BusinessActorView view = kernelActorPort.submitOnboarding(
                    new KernelActorPort.OnboardingCommand(
                            artist.getSlug(),
                            form.name() != null && !form.name().isBlank() ? form.name() : artist.getArtistName(),
                            form.businessId(),
                            form.niu(),
                            form.tradeRegistryNumber(),
                            form.website(),
                            form.contactPhone(),
                            form.businessAddress(),
                            form.businessProfile()
                    ),
                    token
            );
            UUID actorId = view.actorId() != null ? view.actorId() : view.id();
            artist.setKernelActorId(actorId);
            artist.setStatus(ArtistRegistrationStatus.BA_PENDING_APPROVAL);
            artistRepository.save(artist);
            log.info("[provision] BA_SUBMITTED artiste={} actorId={}", artist.getEmail(), actorId);
            return buildStatus(artist, view.governanceStatus());
        } catch (KernelClientException ex) {
            throw translate(ex);
        }
    }

    // ─────────────────────────  Étape « Créer mon organisation »  ─────────────────────────

    @Transactional
    public ProvisioningStatusResponse createOrganization(Artist artist, CreateArtistOrganizationRequest form) {
        // Idempotence : une seule organisation par artiste.
        if (artist.getOrganizationId() != null) {
            throw new IllegalStateException("Une organisation existe deja pour ce compte.");
        }
        if (!ArtistRegistrationStatus.BA_APPROVED.equalsIgnoreCase(artist.getStatus())) {
            throw new IllegalStateException(
                    "Votre profil Business Actor doit d'abord etre approuve (statut: " + artist.getStatus() + ").");
        }
        if (artist.getKernelActorId() == null) {
            throw new IllegalStateException("Identifiant Business Actor introuvable pour ce compte.");
        }

        String token = requireCallerToken();
        String code = form.code() != null && !form.code().isBlank() ? form.code() : artist.getSlug();
        String shortName = form.name() != null && !form.name().isBlank() ? form.name() : artist.getArtistName();
        String longName = form.longName() != null && !form.longName().isBlank() ? form.longName() : shortName;
        String email = form.email() != null && !form.email().isBlank() ? form.email() : artist.getEmail();
        try {
            KernelOrganizationPort.OrganizationView org = kernelOrganizationPort.createOrganization(
                    new KernelOrganizationPort.CreateOrganizationCommand(
                            artist.getKernelActorId(), code, shortName, longName, email),
                    token
            );
            artist.setOrganizationId(org.id());
            artist.setStatus(ArtistRegistrationStatus.ORG_PENDING_APPROVAL);
            artistRepository.save(artist);
            log.info("[provision] ORG_CREATED artiste={} organizationId={}", artist.getEmail(), org.id());
            return buildStatus(artist, null);
        } catch (KernelClientException ex) {
            throw translate(ex);
        }
    }

    // ─────────────────────────  Statut / synchronisation  ─────────────────────────

    /**
     * État courant du parcours. Synchronise le statut local depuis la gouvernance kernel :
     * si le Business Actor est passé APPROVED côté kernel, l'artiste devient {@code BA_APPROVED}.
     */
    @Transactional
    public ProvisioningStatusResponse getStatus(Artist artist) {
        String governanceStatus = null;
        if (artist.getKernelActorId() != null && needsBusinessActorSync(artist.getStatus())) {
            try {
                Optional<KernelActorPort.BusinessActorView> ba =
                        kernelActorPort.getMyBusinessActor(requireCallerToken());
                if (ba.isPresent()) {
                    governanceStatus = ba.get().governanceStatus();
                    syncFromGovernance(artist, governanceStatus);
                }
            } catch (KernelClientException ex) {
                log.debug("[provision] getMyBusinessActor ignore pour {}: {}", artist.getEmail(), ex.getMessage());
            }
        }
        return buildStatus(artist, governanceStatus);
    }

    private boolean needsBusinessActorSync(String status) {
        return ArtistRegistrationStatus.BA_PENDING_APPROVAL.equalsIgnoreCase(status)
                || ArtistRegistrationStatus.BA_APPROVED.equalsIgnoreCase(status);
    }

    private void syncFromGovernance(Artist artist, String governanceStatus) {
        if (governanceStatus == null) {
            return;
        }
        String g = governanceStatus.trim().toUpperCase();
        if (g.contains("APPROVED")
                && ArtistRegistrationStatus.BA_PENDING_APPROVAL.equalsIgnoreCase(artist.getStatus())) {
            artist.setStatus(ArtistRegistrationStatus.BA_APPROVED);
            artistRepository.save(artist);
            log.info("[provision] BA_APPROVED (sync) artiste={}", artist.getEmail());
        } else if (g.contains("REJECT")
                && ArtistRegistrationStatus.BA_PENDING_APPROVAL.equalsIgnoreCase(artist.getStatus())) {
            artist.setStatus(ArtistRegistrationStatus.REJECTED);
            artistRepository.save(artist);
        }
    }

    private ProvisioningStatusResponse buildStatus(Artist artist, String governanceStatus) {
        String status = artist.getStatus();
        int step = stepIndex(status);
        return ProvisioningStatusResponse.builder()
                .status(status)
                .step(step)
                .stepLabel(stepLabel(status))
                .governanceStatus(governanceStatus)
                .businessActorId(artist.getKernelActorId())
                .organizationId(artist.getOrganizationId())
                .tenantId(artist.getTenantId())
                .canSubmitBusinessActor(ArtistRegistrationStatus.canSubmitBusinessActor(status)
                        && artist.getKernelActorId() == null)
                .canCreateOrganization(ArtistRegistrationStatus.BA_APPROVED.equalsIgnoreCase(status)
                        && artist.getOrganizationId() == null)
                .message(stepLabel(status))
                .build();
    }

    private int stepIndex(String status) {
        if (status == null) {
            return 0;
        }
        return switch (status.trim().toUpperCase()) {
            case ArtistRegistrationStatus.PENDING_EMAIL -> 0;
            case ArtistRegistrationStatus.EMAIL_VERIFIED -> 1;
            case ArtistRegistrationStatus.BA_PENDING_APPROVAL -> 2;
            case ArtistRegistrationStatus.BA_APPROVED -> 3;
            case ArtistRegistrationStatus.ORG_PENDING_APPROVAL -> 4;
            case ArtistRegistrationStatus.ACTIVE -> 5;
            default -> 1;
        };
    }

    private String stepLabel(String status) {
        if (status == null) {
            return "Compte cree";
        }
        return switch (status.trim().toUpperCase()) {
            case ArtistRegistrationStatus.PENDING_EMAIL -> "En attente de verification de l'e-mail";
            case ArtistRegistrationStatus.EMAIL_VERIFIED -> "E-mail verifie : soumettez votre profil Business Actor";
            case ArtistRegistrationStatus.BA_PENDING_APPROVAL -> "Business Actor en attente de validation admin";
            case ArtistRegistrationStatus.BA_APPROVED -> "Business Actor approuve : creez votre organisation";
            case ArtistRegistrationStatus.ORG_PENDING_APPROVAL -> "Organisation en attente de validation admin";
            case ArtistRegistrationStatus.ACTIVE -> "Espace actif : votre organisation est approuvee";
            case ArtistRegistrationStatus.REJECTED -> "Demande rejetee par l'administrateur";
            default -> status;
        };
    }

    private String requireCallerToken() {
        String token = RequestContext.accessToken();
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("Jeton d'authentification manquant.");
        }
        return token;
    }

    /** Traduit les erreurs kernel en messages métier explicites (401/403/404/409/MFA/réseau). */
    private RuntimeException translate(KernelClientException ex) {
        Integer code = ex.statusCode() != null ? ex.statusCode().value() : null;
        String errorCode = ex.errorCode();
        if ("MFA_REQUIRED".equalsIgnoreCase(errorCode) || "AUTH_MFA_REQUIRED".equalsIgnoreCase(errorCode)) {
            return new IllegalStateException("MFA_REQUIRED : une validation MFA est requise cote kernel.");
        }
        if (code != null) {
            return switch (code) {
                case 401 -> new IllegalStateException("AUTH_UNAUTHORIZED : session expiree, reconnectez-vous.");
                case 403 -> new IllegalStateException("AUTH_FORBIDDEN : action non autorisee pour ce compte.");
                case 404 -> new IllegalStateException("NOT_FOUND : ressource kernel introuvable.");
                case 409 -> new IllegalStateException("CONFLICT : cette ressource existe deja.");
                default -> code >= 500
                        ? new IllegalStateException("KERNEL_UNAVAILABLE : le kernel est indisponible (5xx).")
                        : new IllegalStateException(ex.getMessage() != null ? ex.getMessage() : "Echec de l'appel kernel.");
            };
        }
        return new IllegalStateException(ex.getMessage() != null ? ex.getMessage() : "NETWORK_ERROR : kernel injoignable.");
    }
}
