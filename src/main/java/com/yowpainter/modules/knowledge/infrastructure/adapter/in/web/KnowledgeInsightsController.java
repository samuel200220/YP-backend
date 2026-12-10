package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.knowledge.application.service.KnowledgeArtistStatsService;
import com.yowpainter.modules.knowledge.application.service.KnowledgePainterMapService;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ArtistKnowledgeStatsResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PainterMapPoint;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Knowledge - Statistiques et carte", description = "Statistiques de l'artiste et carte interactive des peintres")
public class KnowledgeInsightsController {

    private final KnowledgeArtistStatsService statsService;
    private final KnowledgePainterMapService painterMapService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @GetMapping("/knowledge/stats/me")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Statistiques de mes fiches et roadmaps (vues, statuts, top contenus, score)")
    public ResponseEntity<ArtistKnowledgeStatsResponse> myStats(Authentication authentication) {
        return ResponseEntity.ok(statsService.getMyStats(authenticatedUserResolver.requireArtist(authentication)));
    }

    @GetMapping("/public/knowledge/painters")
    @Operation(summary = "Peintres positionnes sur la carte, filtrables par nom/ville (q) ou specialite")
    public ResponseEntity<List<PainterMapPoint>> painters(@RequestParam(required = false) String q,
                                                          @RequestParam(required = false) String specialty) {
        return ResponseEntity.ok(painterMapService.listPainters(q, specialty));
    }

    @GetMapping("/public/knowledge/specialties")
    @Operation(summary = "Specialites declarees par les artistes (pour les filtres)")
    public ResponseEntity<List<String>> specialties() {
        return ResponseEntity.ok(painterMapService.listSpecialties());
    }
}
