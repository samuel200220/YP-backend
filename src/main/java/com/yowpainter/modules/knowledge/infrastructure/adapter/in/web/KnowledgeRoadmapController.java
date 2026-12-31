package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.knowledge.application.service.KnowledgeRoadmapService;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Knowledge - Roadmaps", description = "Parcours d'apprentissage : consultation publique et redaction par les artistes")
public class KnowledgeRoadmapController {

    private final KnowledgeRoadmapService roadmapService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    // ------------------------------------------------------------------ public

    @GetMapping("/public/knowledge/roadmaps")
    @Operation(summary = "Rechercher dans les roadmaps publiees",
            description = "Filtres optionnels : q, category (slug, sous-categories incluses), level, authorId. "
                    + "sort = recent | popular | title.")
    public ResponseEntity<PageResponse<RoadmapResponse>> searchRoadmaps(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) KnowledgeLevel level,
            @RequestParam(required = false) UUID authorId,
            @RequestParam(defaultValue = "recent") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(roadmapService.searchPublished(q, category, level, authorId, sort, page, size));
    }

    @GetMapping("/public/knowledge/roadmaps/{slug}")
    @Operation(summary = "Detail d'une roadmap publiee, avec ses etapes et fiches")
    public ResponseEntity<RoadmapResponse> getRoadmap(@PathVariable String slug,
                                                      @RequestParam(defaultValue = "true") boolean countView) {
        return ResponseEntity.ok(roadmapService.getPublishedBySlug(slug, countView));
    }

    // ------------------------------------------------------------------ artiste

    @GetMapping("/knowledge/roadmaps/me")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Lister mes roadmaps (filtre optionnel par statut)")
    public ResponseEntity<List<RoadmapResponse>> listMine(Authentication authentication,
                                                          @RequestParam(required = false) ContentStatus status) {
        return ResponseEntity.ok(roadmapService.listMine(artist(authentication), status));
    }

    @GetMapping("/knowledge/roadmaps/me/{id}")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Detail d'une de mes roadmaps, quel que soit son statut")
    public ResponseEntity<RoadmapResponse> getMine(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(roadmapService.getMine(artist(authentication), id));
    }

    @PostMapping("/knowledge/roadmaps")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Creer une roadmap (brouillon)")
    public ResponseEntity<RoadmapResponse> create(Authentication authentication,
                                                  @Valid @RequestBody RoadmapRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roadmapService.create(artist(authentication), request));
    }

    @PutMapping("/knowledge/roadmaps/{id}")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Modifier une de mes roadmaps (repasse en brouillon)")
    public ResponseEntity<RoadmapResponse> update(Authentication authentication, @PathVariable UUID id,
                                                  @Valid @RequestBody RoadmapRequest request) {
        return ResponseEntity.ok(roadmapService.update(artist(authentication), id, request));
    }

    @PostMapping("/knowledge/roadmaps/{id}/submit")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Soumettre une roadmap a moderation (toutes ses fiches doivent etre publiees)")
    public ResponseEntity<RoadmapResponse> submit(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(roadmapService.submit(artist(authentication), id));
    }

    @PostMapping("/knowledge/roadmaps/{id}/withdraw")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Retirer une roadmap de la moderation")
    public ResponseEntity<RoadmapResponse> withdraw(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(roadmapService.withdraw(artist(authentication), id));
    }

    @PostMapping("/knowledge/roadmaps/{id}/archive")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Archiver une roadmap publiee")
    public ResponseEntity<RoadmapResponse> archive(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(roadmapService.archive(artist(authentication), id));
    }

    @PostMapping("/knowledge/roadmaps/{id}/restore")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Republier une roadmap archivee")
    public ResponseEntity<RoadmapResponse> restore(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(roadmapService.restore(artist(authentication), id));
    }

    @DeleteMapping("/knowledge/roadmaps/{id}")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Supprimer une de mes roadmaps")
    public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
        roadmapService.delete(artist(authentication), id);
        return ResponseEntity.noContent().build();
    }

    private Artist artist(Authentication authentication) {
        return authenticatedUserResolver.requireArtist(authentication);
    }
}
