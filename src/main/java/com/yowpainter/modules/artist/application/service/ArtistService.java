package com.yowpainter.modules.artist.application.service;

import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ArtistAnalyticsResponse;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ArtistResponse;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ArtistUpdateRequest;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yowpainter.modules.auth.application.port.out.KernelAuthPort;
import com.yowpainter.shared.tenant.TenantMigrationService;
import com.yowpainter.shared.kernel.KernelStatusResolver;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ArtistService {

    private final ArtistRepositoryPort artistRepository;
    private final com.yowpainter.modules.artwork.domain.port.out.ArtworkRepositoryPort artworkRepository;
    private final com.yowpainter.modules.artwork.domain.port.out.ArtworkLikeRepositoryPort artworkLikeRepository;
    private final com.yowpainter.modules.shop.domain.port.out.OrderRepositoryPort orderRepository;
    private final com.yowpainter.modules.event.domain.port.out.EventRepositoryPort eventRepository;
    private final KernelAuthPort kernelAuthPort;
    private final TenantMigrationService tenantMigrationService;
    private final com.yowpainter.config.KernelProperties kernelProperties;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.yowpainter.modules.search.application.service.YowYobSearchSyncService searchSyncService;

    public ArtistResponse getArtistBySlug(String slug) {
        Artist artist = artistRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouve avec le slug: " + slug));
        return mapToResponse(artist);
    }

    public ArtistResponse getArtistById(UUID id) {
        Artist artist = artistRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouve avec l'ID: " + id));
        return mapToResponse(artist);
    }

    public List<ArtistResponse> searchArtists(String query) {
        // Simple search logic for MVP
        String needle = query.toLowerCase();
        return artistRepository.findAll().stream()
                .filter(a -> (a.getArtistName() != null && a.getArtistName().toLowerCase().contains(needle))
                        || (a.getSlug() != null && a.getSlug().toLowerCase().contains(needle))
                        || a.getSpecialtyList().stream().anyMatch(sp -> sp.toLowerCase().contains(needle)))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public ArtistResponse getArtistByEmail(String email) {
        Artist artist = artistRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouve avec l'email: " + email));
        return mapToResponse(artist);
    }

    public ArtistResponse toResponse(Artist artist) {
        return mapToResponse(artist);
    }

    @Transactional
    public ArtistResponse getMyProfileWithSync(Artist artist, String accessToken) {
        if (artist.getOrganizationId() != null && artist.getKernelActorId() != null) {
            String synced = ArtistRegistrationStatus.guardActivation(
                    artist.getStatus(), ArtistRegistrationStatus.ACTIVE, kernelProperties.autoProvisionArtists());
            if (!"ACTIVE".equalsIgnoreCase(artist.getStatus()) && ArtistRegistrationStatus.ACTIVE.equals(synced)) {
                artist.setStatus(synced);
                try {
                    tenantMigrationService.migrateTenant(artist.getOrganizationId());
                } catch (Exception e) {
                    log.error("Failed to run tenant migration for org {}", artist.getOrganizationId(), e);
                }
                artist = artistRepository.save(artist);
            }
            return mapToResponse(artist);
        }

        if (!"ACTIVE".equalsIgnoreCase(artist.getStatus())) {
            try {
                KernelAuthPort.KernelUserProfile profile = kernelAuthPort.me(accessToken);
                
                String oldStatus = artist.getStatus();
                
                if (profile.organizations() != null && !profile.organizations().isEmpty()) {
                    artist.setOrganizationId(profile.organizations().get(0).organizationId());
                }
                if (profile.actorId() != null) {
                    artist.setKernelActorId(profile.actorId());
                }
                if (profile.tenantId() != null) {
                    artist.setTenantId(profile.tenantId());
                }

                String newStatus;
                if (artist.getOrganizationId() != null && artist.getKernelActorId() != null) {
                    newStatus = "ACTIVE";
                } else {
                    newStatus = KernelStatusResolver.determineStatusFromKernel(
                            profile.emailVerified(),
                            profile.registrationStatus(),
                            profile.accountStatus(),
                            profile.organizations(),
                            profile.actorId()
                    );
                }
                
                newStatus = ArtistRegistrationStatus.guardActivation(
                        oldStatus, newStatus, kernelProperties.autoProvisionArtists());
                artist.setStatus(newStatus);
                
                if ("ACTIVE".equalsIgnoreCase(newStatus) && !"ACTIVE".equalsIgnoreCase(oldStatus)) {
                    UUID orgId = artist.getOrganizationId();
                    if (orgId != null) {
                        tenantMigrationService.migrateTenant(orgId);
                    }
                }
                
                artist = artistRepository.save(artist);
            } catch (Exception ex) {
                log.warn("Failed to dynamically sync artist profile from Kernel: {}", ex.getMessage());
            }
        }
        return mapToResponse(artist);
    }

    @Transactional
    public ArtistResponse updateArtist(String email, ArtistUpdateRequest request) {
        Artist artist = artistRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouve"));

        artist.setFirstName(request.getFirstName());
        artist.setLastName(request.getLastName());
        artist.setArtistName(request.getArtistName());
        artist.setBio(request.getBio());
        artist.setBannerUrl(request.getBannerUrl());
        artist.setLocation(request.getLocation());
        if (request.getSpecialties() != null) {
            artist.setSpecialtyList(request.getSpecialties());
        }
        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
            throw new IllegalArgumentException("Latitude et longitude doivent etre renseignees ensemble");
        }
        if (request.getLatitude() != null) {
            artist.setLatitude(request.getLatitude());
            artist.setLongitude(request.getLongitude());
        }

        Artist saved = artistRepository.save(artist);
        if (searchSyncService != null) {
            searchSyncService.syncArtist(saved);
        }
        return mapToResponse(saved);
    }

    public ArtistAnalyticsResponse getArtistAnalytics(String email) {
        long totalArtworks = artworkRepository.count();
        long publishedArtworks = artworkRepository.countByStatus(com.yowpainter.modules.artwork.domain.model.ArtworkStatus.PUBLISHED);
        long totalLikes = artworkLikeRepository.count();
        long totalSales = orderRepository.countByStatus(com.yowpainter.modules.shop.domain.model.OrderStatus.PAID);
        
        java.math.BigDecimal revenue = orderRepository.sumTotalAmountByStatus(com.yowpainter.modules.shop.domain.model.OrderStatus.PAID);
        double totalRevenue = revenue != null ? revenue.doubleValue() : 0.0;
        
        long upcomingEvents = eventRepository.countByStatusAndStartDateTimeAfter(
                com.yowpainter.modules.event.domain.model.EventStatus.PUBLISHED, 
                java.time.LocalDateTime.now()
        );

        return ArtistAnalyticsResponse.builder()
                .totalArtworks(totalArtworks)
                .publishedArtworks(publishedArtworks)
                .totalLikes(totalLikes)
                .totalSales(totalSales)
                .totalRevenue(totalRevenue)
                .upcomingEvents(upcomingEvents)
                .build();
    }

    private ArtistResponse mapToResponse(Artist artist) {
        return ArtistResponse.builder()
                .id(artist.getId())
                .firstName(artist.getFirstName())
                .lastName(artist.getLastName())
                .email(artist.getEmail())
                .artistName(artist.getArtistName())
                .slug(artist.getSlug())
                .bio(artist.getBio())
                .profilePictureUrl(com.yowpainter.shared.utils.UrlSanitizer.sanitizeFileUrl(artist.getProfilePictureUrl()))
                .bannerUrl(com.yowpainter.shared.utils.UrlSanitizer.sanitizeFileUrl(artist.getBannerUrl()))
                .location(artist.getLocation())
                .status(artist.getStatus())
                .specialties(artist.getSpecialtyList())
                .latitude(artist.getLatitude())
                .longitude(artist.getLongitude())
                .build();
    }
}
