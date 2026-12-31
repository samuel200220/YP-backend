package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.knowledge.application.service.OnlineSearchService;
import com.yowpainter.modules.knowledge.domain.model.OnlineReference;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
@Tag(name = "Knowledge - Recherche en ligne", description = "Complement de recherche pour les utilisateurs connectes")
public class KnowledgeOnlineSearchController {

    private final OnlineSearchService onlineSearchService;

    @GetMapping("/online-search")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Chercher en ligne (Wikipedia) un sujet absent de la plateforme")
    public ResponseEntity<List<OnlineReference>> search(@RequestParam String q,
                                                        @RequestParam(required = false) String lang) {
        return ResponseEntity.ok(onlineSearchService.search(q, lang));
    }
}
