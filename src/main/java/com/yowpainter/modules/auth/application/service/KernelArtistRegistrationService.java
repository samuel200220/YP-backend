package com.yowpainter.modules.auth.application.service;

import com.yowpainter.config.KernelProperties;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.application.port.out.KernelAuthPort;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.AuthResponse;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.RegisterRequest;
import com.yowpainter.shared.kernel.KernelClientException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Inscription d'un artiste dans le nouveau pipeline KSM.
 * <p>
 * Ce service ne fait <strong>plus</strong> de provisioning : il se limite à créer le compte
 * utilisateur côté kernel (sign-up) et à l'enregistrer localement. La suite du parcours
 * (« Devenir Business Actor », création d'organisation, approbations) est pilotée en
 * auto-service par l'artiste puis par l'admin (gouvernance), via
 * {@code com.yowpainter.modules.artist.application.service.ArtistProvisioningService} et
 * la gouvernance admin.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KernelArtistRegistrationService {

    private static final String KERNEL_MANAGED_PASSWORD = "{KERNEL_MANAGED}";
    static final int MIN_PAINTING_INFO_LENGTH = 30;

    private final KernelAuthPort kernelAuthPort;
    private final ArtistRepositoryPort artistRepository;
    private final PasswordEncoder passwordEncoder;
    private final KernelProperties kernelProperties;

    @Transactional
    public AuthResponse registerArtist(RegisterRequest request) {
        String paintingInfo = request.getPaintingInfo() == null ? "" : request.getPaintingInfo().strip();
        if (paintingInfo.length() < MIN_PAINTING_INFO_LENGTH) {
            throw new IllegalArgumentException("Decrivez votre genre de peinture ("
                    + MIN_PAINTING_INFO_LENGTH + " caracteres minimum) : l'administrateur en a besoin pour vous valider");
        }

        if (artistRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Un utilisateur avec cet email existe deja");
        }

        String slug = resolveSlug(request);
        String artistName = resolveArtistName(request);
        String platformOrganizationCode = resolvePlatformOrganizationCode();

        try {
            KernelAuthPort.DiscoverSignUpContextsResult discovery =
                    kernelAuthPort.discoverSignUpContexts(platformOrganizationCode);

            Map<String, Object> onboardingData = new LinkedHashMap<>();
            onboardingData.put("platform", "yowpainter");
            onboardingData.put("slug", slug);
            onboardingData.put("organizationCode", slug);
            onboardingData.put("artistName", artistName);

            KernelAuthPort.KernelLoginResult signup = signUpWithDiscovery(
                    discovery,
                    platformOrganizationCode,
                    request,
                    "BUSINESS",
                    "ART",
                    onboardingData
            );

            // Pas de requestEmailVerification ici : le kernel envoie deja le code de verification
            // lors du sign-up. Le redemander declencherait OTP_RESEND_COOLDOWN.

            UUID tenantId = signup.tenantId() != null
                    ? signup.tenantId()
                    : firstContextTenantId(discovery);

            Artist artist = Artist.builder()
                    .firstName(request.getFirstName())
                    .lastName(request.getLastName())
                    .email(request.getEmail())
                    .passwordHash(passwordEncoder.encode(KERNEL_MANAGED_PASSWORD))
                    .role(UserRole.ROLE_ARTIST)
                    .artistName(artistName)
                    .bio(paintingInfo)
                    .slug(slug)
                    .status(resolveInitialStatus(signup))
                    .kernelUserId(signup.userId())
                    .kernelActorId(signup.actorId())
                    .tenantId(tenantId)
                    .profilePictureUrl(request.getImageUrl())
                    .build();

            artistRepository.save(artist);

            AuthResponse response = KernelAuthMapper.toAuthResponse(signup, artist, kernelProperties.baseUrl());
            response.setMessage(buildRegistrationMessage(signup));
            if (Boolean.FALSE.equals(signup.emailVerified())) {
                response.setAccessToken(null);
                response.setRefreshToken(null);
            }
            return response;
        } catch (KernelClientException ex) {
            throw new IllegalArgumentException(resolveKernelErrorMessage(ex));
        }
    }

    /**
     * À la confirmation de l'e-mail : on lie l'identité kernel et on passe l'artiste à
     * {@code EMAIL_VERIFIED}. L'artiste peut alors soumettre son profil Business Actor.
     */
    void applyEmailConfirmedArtist(Artist artist, KernelAuthPort.KernelLoginResult confirmed) {
        linkArtistFromKernel(artist, confirmed);
        if (!ArtistRegistrationStatus.isActive(artist.getStatus())) {
            artist.setStatus(ArtistRegistrationStatus.EMAIL_VERIFIED);
        }
        artistRepository.save(artist);
    }

    boolean isArtistActive(Artist artist) {
        return ArtistRegistrationStatus.isActive(artist.getStatus());
    }

    private KernelAuthPort.KernelLoginResult signUpWithDiscovery(
            KernelAuthPort.DiscoverSignUpContextsResult discovery,
            String platformOrganizationCode,
            RegisterRequest request,
            String accountType,
            String businessType,
            Map<String, Object> onboardingData
    ) {
        if (discovery != null && discovery.contexts() != null && !discovery.contexts().isEmpty()) {
            KernelAuthPort.SignUpContext context = resolveSignUpContext(discovery, platformOrganizationCode);
            if (context != null && context.contextId() != null) {
                return kernelAuthPort.signUpWithContext(
                        new KernelAuthPort.ContextualSignUpCommand(
                                discovery.selectionToken(),
                                context.contextId(),
                                request.getFirstName(),
                                request.getLastName(),
                                request.getEmail(),
                                request.getPassword(),
                                accountType,
                                businessType,
                                onboardingData
                        )
                );
            }
        }

        return kernelAuthPort.signUpWithContext(
                new KernelAuthPort.ContextualSignUpCommand(
                        null,
                        null,
                        request.getFirstName(),
                        request.getLastName(),
                        request.getEmail(),
                        request.getPassword(),
                        accountType,
                        businessType,
                        onboardingData
                )
        );
    }

    private UUID firstContextTenantId(KernelAuthPort.DiscoverSignUpContextsResult discovery) {
        if (discovery.contexts() == null || discovery.contexts().isEmpty()) {
            return null;
        }
        return discovery.contexts().get(0).tenantId();
    }

    private KernelAuthPort.SignUpContext resolveSignUpContext(
            KernelAuthPort.DiscoverSignUpContextsResult discovery,
            String organizationCode
    ) {
        return discovery.contexts().stream()
                .filter(ctx -> organizationCode.equalsIgnoreCase(ctx.organizationCode()))
                .findFirst()
                .orElse(discovery.contexts().get(0));
    }

    private String resolveInitialStatus(KernelAuthPort.KernelLoginResult signup) {
        if (Boolean.TRUE.equals(signup.emailVerified())) {
            return ArtistRegistrationStatus.EMAIL_VERIFIED;
        }
        return ArtistRegistrationStatus.PENDING_EMAIL;
    }

    private String buildRegistrationMessage(KernelAuthPort.KernelLoginResult signup) {
        if (Boolean.TRUE.equals(signup.emailVerified())) {
            return "Inscription enregistree. Vous pouvez desormais soumettre votre profil Business Actor.";
        }
        return "Inscription enregistree. Un e-mail de verification vous a ete envoye pour activer votre compte.";
    }

    private void linkArtistFromKernel(Artist artist, KernelAuthPort.KernelLoginResult loginResult) {
        if (loginResult.userId() != null) {
            artist.setKernelUserId(loginResult.userId());
        }
        if (loginResult.tenantId() != null) {
            artist.setTenantId(loginResult.tenantId());
        }
        if (loginResult.actorId() != null) {
            artist.setKernelActorId(loginResult.actorId());
        }
    }

    private String resolvePlatformOrganizationCode() {
        String code = kernelProperties.signupPlatformOrganizationCode();
        if (code == null || code.isBlank()) {
            return kernelProperties.clientId();
        }
        return code;
    }

    private String resolveArtistName(RegisterRequest request) {
        if (request.getArtistName() != null && !request.getArtistName().isBlank()) {
            return request.getArtistName();
        }
        return request.getFirstName() + " " + request.getLastName();
    }

    private String resolveSlug(RegisterRequest request) {
        String slug = request.getSlug();
        if (slug == null || slug.isBlank()) {
            slug = generateSlug(resolveArtistName(request));
        } else {
            slug = generateSlug(slug);
        }
        if (artistRepository.findBySlug(slug).isPresent()) {
            slug = slug + "-" + UUID.randomUUID().toString().substring(0, 5);
        }
        return slug;
    }

    private String resolveKernelErrorMessage(KernelClientException ex) {
        if (ex.getMessage() != null && !ex.getMessage().isBlank()) {
            return ex.getMessage();
        }
        if (ex.statusCode() != null && ex.statusCode().value() == 401) {
            return "Configuration kernel invalide (client-id / api-key). Verifiez .env.local";
        }
        return "Echec inscription via le kernel";
    }

    private String generateSlug(String input) {
        if (input == null || input.isBlank()) {
            return "artist";
        }
        return input.toLowerCase()
                .trim()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");
    }
}
