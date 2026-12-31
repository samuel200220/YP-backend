package com.yowpainter.modules.admin.infrastructure.adapter.in.web;

import com.yowpainter.modules.admin.application.service.AdminGovernanceService;
import com.yowpainter.modules.admin.application.service.ArtistApprovalService;
import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.AuditLogResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.ArtistApprovalResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.BusinessActorGovernanceResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.GovernanceDecisionRequest;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.OrganizationGovernanceResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.PendingArtistResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.RejectArtistRequest;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Administration de la plateforme (ROLE_ADMIN).
 * <p>La gouvernance (approbation des Business Actors puis des organisations) est relayée à la
 * gouvernance kernel avec le JWT de l'admin connecté — voir {@link AdminGovernanceService}.</p>
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration", description = "Controles globaux de la plateforme (Restreint aux Admins)")
public class AdminController {

    private final com.yowpainter.modules.admin.application.service.AdminService adminService;
    private final ArtistApprovalService artistApprovalService;
    private final AuditLogService auditLogService;
    private final AdminGovernanceService adminGovernanceService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    // ─────────────────────────  Gouvernance : Business Actors  ─────────────────────────

    @GetMapping("/business-actors")
    @Operation(summary = "Lister les Business Actors (par defaut ceux en attente de validation)")
    public ResponseEntity<List<BusinessActorGovernanceResponse>> listBusinessActors(
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(adminGovernanceService.listBusinessActors(status));
    }

    @PostMapping("/business-actors/{id}/approve")
    @Operation(summary = "Approuver un Business Actor (gouvernance kernel)")
    public ResponseEntity<BusinessActorGovernanceResponse> approveBusinessActor(
            @PathVariable UUID id,
            @RequestBody(required = false) GovernanceDecisionRequest request) {
        return ResponseEntity.ok(adminGovernanceService.approveBusinessActor(id, reason(request)));
    }

    @PostMapping("/business-actors/{id}/reject")
    @Operation(summary = "Rejeter un Business Actor (gouvernance kernel)")
    public ResponseEntity<BusinessActorGovernanceResponse> rejectBusinessActor(
            @PathVariable UUID id,
            @RequestBody(required = false) GovernanceDecisionRequest request) {
        return ResponseEntity.ok(adminGovernanceService.rejectBusinessActor(id, reason(request)));
    }

    // ─────────────────────────  Gouvernance : Organisations  ─────────────────────────

    @GetMapping("/organizations")
    @Operation(summary = "Lister les organisations a gouverner")
    public ResponseEntity<List<OrganizationGovernanceResponse>> listOrganizations(
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(adminGovernanceService.listOrganizations(status));
    }

    @PostMapping("/organizations/{id}/approve")
    @Operation(summary = "Approuver une organisation ; active l'espace de l'artiste")
    public ResponseEntity<OrganizationGovernanceResponse> approveOrganization(
            @PathVariable UUID id,
            @RequestBody(required = false) GovernanceDecisionRequest request) {
        return ResponseEntity.ok(adminGovernanceService.approveOrganization(id, reason(request)));
    }

    @PostMapping("/organizations/{id}/reject")
    @Operation(summary = "Rejeter une organisation")
    public ResponseEntity<OrganizationGovernanceResponse> rejectOrganization(
            @PathVariable UUID id,
            @RequestBody(required = false) GovernanceDecisionRequest request) {
        return ResponseEntity.ok(adminGovernanceService.rejectOrganization(id, reason(request)));
    }

    // ─────────────────────────  Vue locale des artistes  ─────────────────────────

    @GetMapping("/artists/pending")
    @Operation(summary = "Lister les artistes en attente (vue locale YowPainter)")
    public ResponseEntity<List<PendingArtistResponse>> listPendingArtists() {
        return ResponseEntity.ok(artistApprovalService.listPendingArtists());
    }

    @PostMapping("/artists/{id}/reject")
    @Operation(summary = "Rejeter localement une demande artiste")
    public ResponseEntity<ArtistApprovalResponse> rejectArtist(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestBody(required = false) RejectArtistRequest request) {
        try {
            ArtistApprovalResponse response = artistApprovalService.rejectArtist(id, request);
            auditLogService.record(authenticatedUserResolver.requireUser(authentication),
                    "ARTIST_REJECTED", "ARTIST", id, null);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/artists/{id}")
    @Operation(summary = "Supprimer definitivement un peintre ou une demande de peintre")
    public ResponseEntity<Void> deleteArtist(Authentication authentication, @PathVariable UUID id) {
        try {
            adminService.deleteArtist(id);
            auditLogService.record(authenticatedUserResolver.requireUser(authentication),
                    "ARTIST_DELETED", "ARTIST", id, null);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ─────────────────────────  Divers plateforme  ─────────────────────────

    @GetMapping("/tenants")
    @Operation(summary = "Lister tous les artistes / tenants enregistres")
    public ResponseEntity<List<Map<String, Object>>> getAllTenants() {
        return ResponseEntity.ok(adminService.getAllTenants());
    }

    @PatchMapping("/tenants/{id}/status")
    @Operation(summary = "Activer ou suspendre un tenant")
    public ResponseEntity<Void> updateTenantStatus(Authentication authentication, @PathVariable UUID id,
                                                   @RequestParam String status) {
        try {
            adminService.updateTenantStatus(id, status);
            auditLogService.record(authenticatedUserResolver.requireUser(authentication),
                    "TENANT_STATUS_CHANGED", "ARTIST", id, status);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/users")
    @Operation(summary = "Lister tous les utilisateurs de la plateforme")
    public ResponseEntity<List<Map<String, Object>>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Supprimer definitivement un utilisateur")
    public ResponseEntity<Void> deleteUser(Authentication authentication, @PathVariable UUID id) {
        try {
            adminService.deleteUser(id);
            auditLogService.record(authenticatedUserResolver.requireUser(authentication),
                    "USER_DELETED", "USER", id, null);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/stats")
    @Operation(summary = "Statistiques globales de la plateforme")
    public ResponseEntity<Map<String, Object>> getGlobalStats() {
        return ResponseEntity.ok(adminService.getGlobalStats());
    }

    @GetMapping("/logs")
    @Operation(summary = "Consulter le journal d'audit (du plus recent au plus ancien)",
            description = "Filtres optionnels : action (ex: KNOWLEDGE_SHEET_APPROVED), targetType (ex: KNOWLEDGE_SHEET).")
    public ResponseEntity<PageResponse<AuditLogResponse>> getAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String targetType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(auditLogService.search(action, targetType, page, size));
    }

    @GetMapping("/me")
    @Operation(summary = "Récupérer le profil de l'administrateur connecté")
    public ResponseEntity<Map<String, String>> getMe(Authentication authentication) {
        var user = authenticatedUserResolver.requireUser(authentication);
        return ResponseEntity.ok(Map.of(
                "email", user.getEmail(),
                "role", user.getRole().name()
        ));
    }

    private static String reason(GovernanceDecisionRequest request) {
        return request != null ? request.reason() : null;
    }
}
