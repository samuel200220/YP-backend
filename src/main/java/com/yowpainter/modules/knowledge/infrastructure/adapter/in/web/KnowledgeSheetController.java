package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.knowledge.application.service.KnowledgeSheetService;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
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
@Tag(name = "Knowledge - Fiches", description = "Fiches de connaissance : consultation publique et redaction par les artistes")
public class KnowledgeSheetController {

    private final KnowledgeSheetService sheetService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    // ------------------------------------------------------------------ public

    @GetMapping("/public/knowledge/sheets")
    @Operation(summary = "Rechercher dans les fiches publiees",
            description = "Filtres optionnels : q (texte), category (slug, sous-categories incluses), level, tag (slug), "
                    + "authorId. sort = recent | popular | title.")
    public ResponseEntity<PageResponse<SheetResponse>> searchSheets(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) KnowledgeLevel level,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) UUID authorId,
            @RequestParam(defaultValue = "recent") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(sheetService.searchPublished(q, category, level, tag, authorId, sort, page, size));
    }

    @GetMapping("/public/knowledge/sheets/{slug}")
    @Operation(summary = "Detail d'une fiche publiee (incremente le compteur de vues sauf si countView=false)")
    public ResponseEntity<SheetResponse> getSheet(@PathVariable String slug,
                                                  @RequestParam(defaultValue = "true") boolean countView) {
        return ResponseEntity.ok(sheetService.getPublishedBySlug(slug, countView));
    }

    // ------------------------------------------------------------------ artiste

    @GetMapping("/knowledge/sheets/me")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Lister mes fiches (filtre optionnel par statut)")
    public ResponseEntity<List<SheetResponse>> listMine(Authentication authentication,
                                                        @RequestParam(required = false) ContentStatus status) {
        return ResponseEntity.ok(sheetService.listMine(artist(authentication), status));
    }

    @GetMapping("/knowledge/sheets/me/{id}")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Detail d'une de mes fiches, quel que soit son statut")
    public ResponseEntity<SheetResponse> getMine(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(sheetService.getMine(artist(authentication), id));
    }

    @PostMapping("/knowledge/sheets")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Creer une fiche (brouillon)")
    public ResponseEntity<SheetResponse> create(Authentication authentication,
                                                @Valid @RequestBody SheetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sheetService.create(artist(authentication), request));
    }

    @PutMapping("/knowledge/sheets/{id}")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Modifier une de mes fiches (repasse en brouillon)")
    public ResponseEntity<SheetResponse> update(Authentication authentication, @PathVariable UUID id,
                                                @Valid @RequestBody SheetRequest request) {
        return ResponseEntity.ok(sheetService.update(artist(authentication), id, request));
    }

    @PostMapping("/knowledge/sheets/{id}/submit")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Soumettre une fiche a moderation (compte artiste valide requis)")
    public ResponseEntity<SheetResponse> submit(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(sheetService.submit(artist(authentication), id));
    }

    @PostMapping("/knowledge/sheets/{id}/withdraw")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Retirer une fiche de la moderation (retour en brouillon)")
    public ResponseEntity<SheetResponse> withdraw(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(sheetService.withdraw(artist(authentication), id));
    }

    @PostMapping("/knowledge/sheets/{id}/archive")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Archiver une fiche publiee")
    public ResponseEntity<SheetResponse> archive(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(sheetService.archive(artist(authentication), id));
    }

    @PostMapping("/knowledge/sheets/{id}/restore")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Republier une fiche archivee")
    public ResponseEntity<SheetResponse> restore(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(sheetService.restore(artist(authentication), id));
    }

    @DeleteMapping("/knowledge/sheets/{id}")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Supprimer une de mes fiches")
    public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
        sheetService.delete(artist(authentication), id);
        return ResponseEntity.noContent().build();
    }

    private Artist artist(Authentication authentication) {
        return authenticatedUserResolver.requireArtist(authentication);
    }
}
