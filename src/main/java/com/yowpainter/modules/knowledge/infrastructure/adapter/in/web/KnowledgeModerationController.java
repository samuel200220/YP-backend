package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.knowledge.application.service.KnowledgeModerationService;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.BatchModerationRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.BatchModerationResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ModerationQueueResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RejectRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/knowledge/moderation")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Knowledge - Moderation", description = "File d'attente et decisions de moderation des fiches et roadmaps (Admin)")
public class KnowledgeModerationController {

    private final KnowledgeModerationService moderationService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @GetMapping("/queue")
    @Operation(summary = "Contenus en attente de moderation (fiches et roadmaps, les plus anciens d'abord)")
    public ResponseEntity<ModerationQueueResponse> queue() {
        return ResponseEntity.ok(moderationService.getQueue());
    }

    @GetMapping("/sheets")
    @Operation(summary = "Lister les fiches de toute la plateforme (filtre optionnel par statut)")
    public ResponseEntity<List<SheetResponse>> listSheets(@RequestParam(required = false) ContentStatus status) {
        return ResponseEntity.ok(moderationService.listSheets(status));
    }

    @GetMapping("/roadmaps")
    @Operation(summary = "Lister les roadmaps de toute la plateforme (filtre optionnel par statut)")
    public ResponseEntity<List<RoadmapResponse>> listRoadmaps(@RequestParam(required = false) ContentStatus status) {
        return ResponseEntity.ok(moderationService.listRoadmaps(status));
    }

    @GetMapping("/sheets/{id}")
    @Operation(summary = "Detail complet d'une fiche, quel que soit son statut")
    public ResponseEntity<SheetResponse> getSheet(@PathVariable UUID id) {
        return ResponseEntity.ok(moderationService.getSheet(id));
    }

    @GetMapping("/roadmaps/{id}")
    @Operation(summary = "Detail complet d'une roadmap, quel que soit son statut")
    public ResponseEntity<RoadmapResponse> getRoadmap(@PathVariable UUID id) {
        return ResponseEntity.ok(moderationService.getRoadmap(id));
    }

    @PostMapping("/sheets/{id}/approve")
    @Operation(summary = "Approuver une fiche en revision (publication + notification de l'auteur)")
    public ResponseEntity<SheetResponse> approveSheet(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(moderationService.approveSheet(authenticatedUserResolver.requireUser(authentication), id));
    }

    @PostMapping("/sheets/{id}/reject")
    @Operation(summary = "Rejeter une fiche en revision avec un motif facultatif")
    public ResponseEntity<SheetResponse> rejectSheet(Authentication authentication, @PathVariable UUID id,
                                                     @Valid @RequestBody(required = false) RejectRequest request) {
        return ResponseEntity.ok(moderationService.rejectSheet(
                authenticatedUserResolver.requireUser(authentication), id, reason(request)));
    }

    @PostMapping("/roadmaps/{id}/approve")
    @Operation(summary = "Approuver une roadmap en revision (toutes ses fiches doivent etre publiees)")
    public ResponseEntity<RoadmapResponse> approveRoadmap(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(moderationService.approveRoadmap(authenticatedUserResolver.requireUser(authentication), id));
    }

    @PostMapping("/roadmaps/{id}/reject")
    @Operation(summary = "Rejeter une roadmap en revision avec un motif facultatif")
    public ResponseEntity<RoadmapResponse> rejectRoadmap(Authentication authentication, @PathVariable UUID id,
                                                         @Valid @RequestBody(required = false) RejectRequest request) {
        return ResponseEntity.ok(moderationService.rejectRoadmap(
                authenticatedUserResolver.requireUser(authentication), id, reason(request)));
    }

    @PostMapping("/batch")
    @Operation(summary = "Approuver ou rejeter plusieurs fiches ou roadmaps ; chaque entree est traitee independamment")
    public ResponseEntity<BatchModerationResponse> batch(Authentication authentication,
                                                         @Valid @RequestBody BatchModerationRequest request) {
        return ResponseEntity.ok(moderationService.moderateBatch(
                authenticatedUserResolver.requireUser(authentication), request));
    }

    @DeleteMapping("/sheets/{id}")
    @Operation(summary = "Supprimer une fiche non conforme (l'auteur est notifie)")
    public ResponseEntity<Void> deleteSheet(Authentication authentication, @PathVariable UUID id) {
        moderationService.deleteSheet(authenticatedUserResolver.requireUser(authentication), id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/roadmaps/{id}")
    @Operation(summary = "Supprimer une roadmap non conforme (l'auteur est notifie)")
    public ResponseEntity<Void> deleteRoadmap(Authentication authentication, @PathVariable UUID id) {
        moderationService.deleteRoadmap(authenticatedUserResolver.requireUser(authentication), id);
        return ResponseEntity.noContent().build();
    }

    private static String reason(RejectRequest request) {
        return request == null ? null : request.getReason();
    }
}
