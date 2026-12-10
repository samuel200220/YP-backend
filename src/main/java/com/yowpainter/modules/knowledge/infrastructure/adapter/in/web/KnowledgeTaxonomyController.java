package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.knowledge.application.service.KnowledgeTaxonomyService;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.CategoryRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.CategoryResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TagRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TagResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TechniqueRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TechniqueResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Knowledge - Taxonomie", description = "Categories, tags et techniques de la plateforme d'apprentissage")
public class KnowledgeTaxonomyController {

    private final KnowledgeTaxonomyService taxonomyService;

    // ------------------------------------------------------------------ public

    @GetMapping("/public/knowledge/categories")
    @Operation(summary = "Lister les categories (plate, ou arborescente avec tree=true)")
    public ResponseEntity<List<CategoryResponse>> listCategories(
            @RequestParam(defaultValue = "false") boolean tree) {
        return ResponseEntity.ok(tree ? taxonomyService.getCategoryTree() : taxonomyService.listCategories());
    }

    @GetMapping("/public/knowledge/categories/{slug}")
    @Operation(summary = "Detail d'une categorie par slug")
    public ResponseEntity<CategoryResponse> getCategory(@PathVariable String slug) {
        return ResponseEntity.ok(taxonomyService.getCategoryBySlug(slug));
    }

    @GetMapping("/public/knowledge/tags")
    @Operation(summary = "Lister les tags")
    public ResponseEntity<List<TagResponse>> listTags() {
        return ResponseEntity.ok(taxonomyService.listTags());
    }

    @GetMapping("/public/knowledge/techniques")
    @Operation(summary = "Lister les techniques picturales")
    public ResponseEntity<List<TechniqueResponse>> listTechniques() {
        return ResponseEntity.ok(taxonomyService.listTechniques());
    }

    @GetMapping("/public/knowledge/techniques/{slug}")
    @Operation(summary = "Detail d'une technique par slug")
    public ResponseEntity<TechniqueResponse> getTechnique(@PathVariable String slug) {
        return ResponseEntity.ok(taxonomyService.getTechniqueBySlug(slug));
    }

    // ------------------------------------------------------------------ admin : categories

    @PostMapping("/admin/knowledge/categories")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Creer une categorie (Admin)")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taxonomyService.createCategory(request));
    }

    @PutMapping("/admin/knowledge/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Modifier / renommer / deplacer une categorie (Admin)")
    public ResponseEntity<CategoryResponse> updateCategory(@PathVariable UUID id,
                                                           @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(taxonomyService.updateCategory(id, request));
    }

    @DeleteMapping("/admin/knowledge/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer une categorie (Admin) ; ses sous-categories remontent d'un niveau")
    public ResponseEntity<Void> deleteCategory(@PathVariable UUID id) {
        taxonomyService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ admin : tags

    @PostMapping("/admin/knowledge/tags")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Creer un tag (Admin)")
    public ResponseEntity<TagResponse> createTag(@Valid @RequestBody TagRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taxonomyService.createTag(request));
    }

    @PutMapping("/admin/knowledge/tags/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Renommer un tag (Admin)")
    public ResponseEntity<TagResponse> updateTag(@PathVariable UUID id, @Valid @RequestBody TagRequest request) {
        return ResponseEntity.ok(taxonomyService.updateTag(id, request));
    }

    @DeleteMapping("/admin/knowledge/tags/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un tag (Admin)")
    public ResponseEntity<Void> deleteTag(@PathVariable UUID id) {
        taxonomyService.deleteTag(id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ admin : techniques

    @PostMapping("/admin/knowledge/techniques")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Creer une technique (Admin)")
    public ResponseEntity<TechniqueResponse> createTechnique(@Valid @RequestBody TechniqueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taxonomyService.createTechnique(request));
    }

    @PutMapping("/admin/knowledge/techniques/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Modifier une technique (Admin)")
    public ResponseEntity<TechniqueResponse> updateTechnique(@PathVariable UUID id,
                                                             @Valid @RequestBody TechniqueRequest request) {
        return ResponseEntity.ok(taxonomyService.updateTechnique(id, request));
    }

    @DeleteMapping("/admin/knowledge/techniques/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer une technique (Admin)")
    public ResponseEntity<Void> deleteTechnique(@PathVariable UUID id) {
        taxonomyService.deleteTechnique(id);
        return ResponseEntity.noContent().build();
    }
}
