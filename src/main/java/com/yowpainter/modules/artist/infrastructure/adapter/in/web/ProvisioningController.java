package com.yowpainter.modules.artist.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.application.service.ArtistProvisioningService;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.BecomeBusinessActorRequest;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.CreateArtistOrganizationRequest;
import com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto.ProvisioningStatusResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Auto-service du parcours de provisioning de l'artiste (nouveau pipeline KSM).
 * <p>Le frontend n'appelle jamais le kernel directement : tout passe par ces endpoints,
 * qui relaient le JWT de l'artiste connecté.</p>
 */
@RestController
@RequestMapping("/api/artist/provisioning")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ARTIST')")
@Tag(name = "Artist Provisioning", description = "Parcours artiste : devenir Business Actor puis creer son organisation")
public class ProvisioningController {

    private final ArtistProvisioningService provisioningService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @GetMapping("/status")
    @Operation(summary = "Etat du parcours de provisioning de l'artiste connecte")
    public ResponseEntity<ProvisioningStatusResponse> status(Authentication authentication) {
        return ResponseEntity.ok(
                provisioningService.getStatus(authenticatedUserResolver.requireArtist(authentication)));
    }

    @PostMapping("/business-actor")
    @Operation(summary = "Devenir Business Actor (soumission du profil commercial)")
    public ResponseEntity<ProvisioningStatusResponse> becomeBusinessActor(
            @Valid @RequestBody BecomeBusinessActorRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(provisioningService.submitBusinessActor(
                authenticatedUserResolver.requireArtist(authentication), request));
    }

    @PostMapping("/organization")
    @Operation(summary = "Creer mon organisation dans l'espace actif (Business Actor approuve)")
    public ResponseEntity<ProvisioningStatusResponse> createOrganization(
            @Valid @RequestBody CreateArtistOrganizationRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(provisioningService.createOrganization(
                authenticatedUserResolver.requireArtist(authentication), request));
    }
}
