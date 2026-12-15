package com.yowpainter.modules.admin.infrastructure.adapter.in.web;

import com.yowpainter.modules.admin.application.service.ArtistApprovalService;
import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.AuditLogResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.ApproveArtistMfaRequest;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.ApproveArtistMfaResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.ApproveArtistRequest;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.ArtistApprovalResponse;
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

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration", description = "Controles globaux de la plateforme (Restreint aux Admins)")
public class AdminController {

    private final com.yowpainter.modules.admin.application.service.AdminService adminService;
    private final ArtistApprovalService artistApprovalService;
    private final AuditLogService auditLogService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @GetMapping("/artists/pending")
    @Operation(summary = "Lister les artistes en attente de validation")
    public ResponseEntity<List<PendingArtistResponse>> listPendingArtists() {
        return ResponseEntity.ok(artistApprovalService.listPendingArtists());
    }

    @PostMapping("/artists/{id}/approve")
    @Operation(summary = "Approuver un artiste et provisionner son espace Kernel")
    public ResponseEntity<ApproveArtistMfaResponse> approveArtist(
            @PathVariable UUID id,
            @RequestBody(required = false) ApproveArtistRequest request
    ) {
        try {
            return ResponseEntity.ok(artistApprovalService.approveArtist(id, request));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApproveArtistMfaResponse.builder()
                    .status("ERROR")
                    .message(ex.getMessage())
                    .build());
        }
    }

    @PostMapping("/artists/{id}/approve/confirm")
    @Operation(summary = "Confirmer le code MFA pour finaliser l'approbation de l'artiste")
    public ResponseEntity<ApproveArtistMfaResponse> confirmApproveArtist(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestBody ApproveArtistMfaRequest request
    ) {
        try {
            ApproveArtistMfaResponse response = artistApprovalService.confirmApproveArtist(id, request);
            auditLogService.record(authenticatedUserResolver.requireUser(authentication),
                    "ARTIST_APPROVED", "ARTIST", id, null);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApproveArtistMfaResponse.builder()
                    .status("ERROR")
                    .message(ex.getMessage())
                    .build());
        }
    }

    @PostMapping("/artists/{id}/reject")
    @Operation(summary = "Refuser une demande artiste")
    public ResponseEntity<ArtistApprovalResponse> rejectArtist(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestBody(required = false) RejectArtistRequest request
    ) {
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
}
