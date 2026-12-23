package com.yowpainter.modules.admin.application.service;

import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.ArtistApprovalResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.PendingArtistResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.RejectArtistRequest;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Vue locale YowPainter des artistes en cours de provisioning.
 * <p>
 * Dans le nouveau pipeline, l'approbation réelle (Business Actor puis organisation) est
 * assurée par {@link AdminGovernanceService} contre la gouvernance kernel. Ce service ne fait
 * plus de provisioning : il expose seulement la liste locale des artistes « en attente » et un
 * rejet local (drapeau YowPainter).
 * </p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ArtistApprovalService {

    private final ArtistRepositoryPort artistRepository;

    public List<PendingArtistResponse> listPendingArtists() {
        return artistRepository.findByStatusIn(ArtistRegistrationStatus.pendingAdminApprovalStatuses()).stream()
                .sorted(Comparator.comparing(Artist::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toPendingResponse)
                .toList();
    }

    @Transactional
    public ArtistApprovalResponse rejectArtist(UUID artistId, RejectArtistRequest request) {
        Artist artist = artistRepository.findById(artistId)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouve"));

        artist.setStatus(ArtistRegistrationStatus.REJECTED);
        artistRepository.save(artist);

        String reason = request != null ? request.getReason() : null;
        log.info("Artiste {} rejete localement{}", artist.getEmail(),
                reason != null && !reason.isBlank() ? " : " + reason : "");

        return ArtistApprovalResponse.builder()
                .artistId(artist.getId())
                .email(artist.getEmail())
                .status(ArtistRegistrationStatus.REJECTED)
                .message("Demande artiste rejetee.")
                .build();
    }

    private PendingArtistResponse toPendingResponse(Artist artist) {
        return PendingArtistResponse.builder()
                .id(artist.getId())
                .email(artist.getEmail())
                .firstName(artist.getFirstName())
                .lastName(artist.getLastName())
                .artistName(artist.getArtistName())
                .slug(artist.getSlug())
                .location(artist.getLocation())
                .specialties(artist.getSpecialtyList())
                .bio(artist.getBio())
                .status(artist.getStatus())
                .kernelUserId(artist.getKernelUserId())
                .kernelActorId(artist.getKernelActorId())
                .organizationId(artist.getOrganizationId())
                .tenantId(artist.getTenantId())
                .createdAt(artist.getCreatedAt())
                .build();
    }
}
