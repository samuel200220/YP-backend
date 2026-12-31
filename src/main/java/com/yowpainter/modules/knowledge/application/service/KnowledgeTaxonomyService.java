package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeTag;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeTechnique;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeCategoryRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeTagRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeTechniqueRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.CategoryRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.CategoryResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TagRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TagResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TechniqueRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TechniqueResponse;
import com.yowpainter.shared.utils.SlugUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Gestion de la taxonomie des savoirs : categories hierarchiques, tags et techniques.
 * Lecture publique, ecriture reservee a l'administrateur.
 */
@Service
@RequiredArgsConstructor
public class KnowledgeTaxonomyService {

    private final KnowledgeCategoryRepositoryPort categoryRepository;
    private final KnowledgeTagRepositoryPort tagRepository;
    private final KnowledgeTechniqueRepositoryPort techniqueRepository;
    private final KnowledgeSheetRepositoryPort sheetRepository;

    // =====================================================================
    // Categories
    // =====================================================================

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        List<KnowledgeCategory> all = categoryRepository.findAllOrdered();
        Map<UUID, Long> counts = aggregateDescendantCounts(all, sheetRepository.countPublishedByCategory());
        return all.stream()
                .map(category -> toCategoryResponse(category, counts))
                .toList();
    }

    /** Vue arborescente : seules les racines sont renvoyees, avec leurs enfants imbriques. */
    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategoryTree() {
        List<KnowledgeCategory> all = categoryRepository.findAllOrdered();
        Map<UUID, Long> counts = aggregateDescendantCounts(all, sheetRepository.countPublishedByCategory());
        Map<UUID, CategoryResponse> byId = new LinkedHashMap<>();
        for (KnowledgeCategory category : all) {
            CategoryResponse response = toCategoryResponse(category, counts);
            response.setChildren(new ArrayList<>());
            byId.put(category.getId(), response);
        }
        List<CategoryResponse> roots = new ArrayList<>();
        for (CategoryResponse response : byId.values()) {
            CategoryResponse parent = response.getParentId() != null ? byId.get(response.getParentId()) : null;
            if (parent != null) {
                parent.getChildren().add(response);
            } else {
                roots.add(response);
            }
        }
        return roots;
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryBySlug(String slug) {
        KnowledgeCategory target = requireCategoryBySlug(slug);
        List<KnowledgeCategory> all = categoryRepository.findAllOrdered();
        Map<UUID, Long> counts = aggregateDescendantCounts(all, sheetRepository.countPublishedByCategory());
        return toCategoryResponse(target, counts);
    }

    /** Agrege les compteurs de fiches publiees en incluant toutes les sous-categories descendantes. */
    private Map<UUID, Long> aggregateDescendantCounts(List<KnowledgeCategory> all, Map<UUID, Long> directCounts) {
        Map<UUID, List<UUID>> childrenByParent = new LinkedHashMap<>();
        for (KnowledgeCategory category : all) {
            if (category.getParentId() != null) {
                childrenByParent.computeIfAbsent(category.getParentId(), k -> new ArrayList<>()).add(category.getId());
            }
        }
        Map<UUID, Long> aggregated = new LinkedHashMap<>();
        for (KnowledgeCategory category : all) {
            computeSubtreeCount(category.getId(), directCounts, childrenByParent, aggregated, new HashSet<>());
        }
        return aggregated;
    }

    private long computeSubtreeCount(UUID id, Map<UUID, Long> directCounts,
                                     Map<UUID, List<UUID>> childrenByParent,
                                     Map<UUID, Long> memo, Set<UUID> visiting) {
        Long cached = memo.get(id);
        if (cached != null) {
            return cached;
        }
        if (!visiting.add(id)) {
            return 0L;
        }
        long total = directCounts.getOrDefault(id, 0L);
        for (UUID childId : childrenByParent.getOrDefault(id, List.of())) {
            total += computeSubtreeCount(childId, directCounts, childrenByParent, memo, visiting);
        }
        visiting.remove(id);
        memo.put(id, total);
        return total;
    }

    /**
     * Identifiants de la categorie et de toutes ses sous-categories (filtrage des fiches
     * d'une categorie racine comme "Peinture").
     */
    @Transactional(readOnly = true)
    public Set<UUID> collectCategoryAndDescendantIds(String slug) {
        KnowledgeCategory root = requireCategoryBySlug(slug);
        Map<UUID, List<UUID>> childrenByParent = new LinkedHashMap<>();
        for (KnowledgeCategory category : categoryRepository.findAllOrdered()) {
            if (category.getParentId() != null) {
                childrenByParent.computeIfAbsent(category.getParentId(), k -> new ArrayList<>()).add(category.getId());
            }
        }
        Set<UUID> result = new HashSet<>();
        java.util.Deque<UUID> queue = new java.util.ArrayDeque<>();
        queue.add(root.getId());
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            if (result.add(current)) {
                queue.addAll(childrenByParent.getOrDefault(current, List.of()));
            }
        }
        return result;
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        KnowledgeCategory category = KnowledgeCategory.builder()
                .name(request.getName().trim())
                .slug(resolveNewSlug(request.getSlug(), request.getName(), categoryRepository::existsBySlug))
                .description(request.getDescription())
                .icon(request.getIcon())
                .color(request.getColor())
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .parent(request.getParentId() != null ? requireCategory(request.getParentId()) : null)
                .build();
        return toCategoryResponse(categoryRepository.save(category), Map.of());
    }

    @Transactional
    public CategoryResponse updateCategory(UUID id, CategoryRequest request) {
        KnowledgeCategory category = requireCategory(id);

        category.setName(request.getName().trim());
        if (request.getSlug() != null && !request.getSlug().isBlank()) {
            String slug = SlugUtils.slugify(request.getSlug());
            if (!slug.equals(category.getSlug()) && categoryRepository.existsBySlug(slug)) {
                throw new IllegalArgumentException("Ce slug de categorie est deja utilise : " + slug);
            }
            category.setSlug(slug);
        }
        category.setDescription(request.getDescription());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());
        if (request.getDisplayOrder() != null) {
            category.setDisplayOrder(request.getDisplayOrder());
        }
        category.setParent(resolveParent(category, request.getParentId()));

        return toCategoryResponse(categoryRepository.save(category), sheetRepository.countPublishedByCategory());
    }

    /**
     * Supprime une categorie. Ses sous-categories sont rattachees a son parent.
     * Refuse si des fiches y sont encore classees.
     */
    @Transactional
    public void deleteCategory(UUID id) {
        KnowledgeCategory category = requireCategory(id);
        long sheetCount = sheetRepository.countByCategoryId(id);
        if (sheetCount > 0) {
            throw new IllegalArgumentException("Impossible de supprimer la categorie : " + sheetCount
                    + " fiche(s) y sont classees. Reclassez-les d'abord.");
        }
        for (KnowledgeCategory child : categoryRepository.findByParentId(id)) {
            child.setParent(category.getParent());
            categoryRepository.save(child);
        }
        categoryRepository.delete(category);
    }

    KnowledgeCategory requireCategory(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Categorie introuvable : " + id));
    }

    KnowledgeCategory requireCategoryBySlug(String slug) {
        return categoryRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Categorie introuvable : " + slug));
    }

    /** Interdit de rattacher une categorie a elle-meme ou a l'un de ses descendants. */
    private KnowledgeCategory resolveParent(KnowledgeCategory category, UUID parentId) {
        if (parentId == null) {
            return null;
        }
        if (parentId.equals(category.getId())) {
            throw new IllegalArgumentException("Une categorie ne peut pas etre son propre parent");
        }
        KnowledgeCategory parent = requireCategory(parentId);
        Set<UUID> visited = new HashSet<>();
        KnowledgeCategory cursor = parent;
        while (cursor != null && visited.add(cursor.getId())) {
            if (Objects.equals(cursor.getId(), category.getId())) {
                throw new IllegalArgumentException("Hierarchie invalide : cycle detecte entre categories");
            }
            cursor = cursor.getParent();
        }
        return parent;
    }

    private CategoryResponse toCategoryResponse(KnowledgeCategory category, Map<UUID, Long> publishedCounts) {
        return CategoryResponse.builder()
                .id(category.getId())
                .parentId(category.getParentId())
                .name(category.getName())
                .slug(category.getSlug())
                .description(category.getDescription())
                .icon(category.getIcon())
                .color(category.getColor())
                .displayOrder(category.getDisplayOrder())
                .publishedSheetCount(publishedCounts.getOrDefault(category.getId(), 0L))
                .build();
    }

    // =====================================================================
    // Tags
    // =====================================================================

    @Transactional(readOnly = true)
    public List<TagResponse> listTags() {
        return tagRepository.findAllOrdered().stream().map(this::toTagResponse).toList();
    }

    @Transactional
    public TagResponse createTag(TagRequest request) {
        String slug = SlugUtils.slugify(request.getName());
        if (slug.isBlank()) {
            throw new IllegalArgumentException("Nom de tag invalide");
        }
        if (tagRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException("Ce tag existe deja : " + slug);
        }
        return toTagResponse(tagRepository.save(KnowledgeTag.builder()
                .name(request.getName().trim())
                .slug(slug)
                .build()));
    }

    @Transactional
    public TagResponse updateTag(UUID id, TagRequest request) {
        KnowledgeTag tag = requireTag(id);
        String slug = SlugUtils.slugify(request.getName());
        if (slug.isBlank()) {
            throw new IllegalArgumentException("Nom de tag invalide");
        }
        if (!slug.equals(tag.getSlug()) && tagRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException("Ce tag existe deja : " + slug);
        }
        tag.setName(request.getName().trim());
        tag.setSlug(slug);
        return toTagResponse(tagRepository.save(tag));
    }

    @Transactional
    public void deleteTag(UUID id) {
        tagRepository.delete(requireTag(id));
    }

    /**
     * Resout une liste de libelles en tags, en creant ceux qui n'existent pas encore.
     * Utilise lors de l'enregistrement d'une fiche.
     */
    @Transactional
    public List<KnowledgeTag> resolveOrCreateTags(List<String> names) {
        if (names == null || names.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, KnowledgeTag> resolved = new LinkedHashMap<>();
        for (String raw : names) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String slug = SlugUtils.slugify(raw);
            if (slug.isBlank() || resolved.containsKey(slug)) {
                continue;
            }
            KnowledgeTag tag = tagRepository.findBySlug(slug)
                    .orElseGet(() -> tagRepository.save(KnowledgeTag.builder()
                            .name(raw.trim())
                            .slug(slug)
                            .build()));
            resolved.put(slug, tag);
        }
        return new ArrayList<>(resolved.values());
    }

    private KnowledgeTag requireTag(UUID id) {
        return tagRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tag introuvable : " + id));
    }

    TagResponse toTagResponse(KnowledgeTag tag) {
        return TagResponse.builder().id(tag.getId()).name(tag.getName()).slug(tag.getSlug()).build();
    }

    // =====================================================================
    // Techniques
    // =====================================================================

    @Transactional(readOnly = true)
    public List<TechniqueResponse> listTechniques() {
        return techniqueRepository.findAllOrdered().stream()
                .map(this::toTechniqueResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TechniqueResponse getTechniqueBySlug(String slug) {
        return toTechniqueResponse(techniqueRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Technique introuvable : " + slug)));
    }

    @Transactional
    public TechniqueResponse createTechnique(TechniqueRequest request) {
        KnowledgeTechnique technique = KnowledgeTechnique.builder()
                .name(request.getName().trim())
                .slug(resolveNewSlug(request.getSlug(), request.getName(), techniqueRepository::existsBySlug))
                .description(request.getDescription())
                .icon(request.getIcon())
                .level(request.getLevel())
                .sheetId(validateTechniqueSheet(request.getSheetId()))
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .build();
        return toTechniqueResponse(techniqueRepository.save(technique));
    }

    @Transactional
    public TechniqueResponse updateTechnique(UUID id, TechniqueRequest request) {
        KnowledgeTechnique technique = techniqueRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Technique introuvable : " + id));
        technique.setName(request.getName().trim());
        if (request.getSlug() != null && !request.getSlug().isBlank()) {
            String slug = SlugUtils.slugify(request.getSlug());
            if (!slug.equals(technique.getSlug()) && techniqueRepository.existsBySlug(slug)) {
                throw new IllegalArgumentException("Ce slug de technique est deja utilise : " + slug);
            }
            technique.setSlug(slug);
        }
        technique.setDescription(request.getDescription());
        technique.setIcon(request.getIcon());
        technique.setLevel(request.getLevel());
        technique.setSheetId(validateTechniqueSheet(request.getSheetId()));
        if (request.getDisplayOrder() != null) {
            technique.setDisplayOrder(request.getDisplayOrder());
        }
        return toTechniqueResponse(techniqueRepository.save(technique));
    }

    @Transactional
    public void deleteTechnique(UUID id) {
        techniqueRepository.delete(techniqueRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Technique introuvable : " + id)));
    }

    private UUID validateTechniqueSheet(UUID sheetId) {
        if (sheetId == null) {
            return null;
        }
        KnowledgeSheet sheet = sheetRepository.findById(sheetId)
                .orElseThrow(() -> new IllegalArgumentException("Fiche introuvable : " + sheetId));
        if (!sheet.isPublished()) {
            throw new IllegalArgumentException("Une technique ne peut referencer qu'une fiche publiee");
        }
        return sheetId;
    }

    /** La fiche de reference n'est exposee que si elle est publiee ("fiche a venir" sinon). */
    private TechniqueResponse toTechniqueResponse(KnowledgeTechnique technique) {
        KnowledgeSheet sheet = technique.getSheetId() == null ? null
                : sheetRepository.findById(technique.getSheetId()).filter(KnowledgeSheet::isPublished).orElse(null);
        return TechniqueResponse.builder()
                .id(technique.getId())
                .name(technique.getName())
                .slug(technique.getSlug())
                .description(technique.getDescription())
                .icon(technique.getIcon())
                .level(technique.getLevel())
                .displayOrder(technique.getDisplayOrder())
                .sheetId(sheet != null ? sheet.getId() : null)
                .sheetSlug(sheet != null ? sheet.getSlug() : null)
                .sheetTitle(sheet != null ? sheet.getTitle() : null)
                .build();
    }

    // =====================================================================
    // Utilitaires
    // =====================================================================

    private String resolveNewSlug(String requestedSlug, String name, java.util.function.Predicate<String> exists) {
        if (requestedSlug != null && !requestedSlug.isBlank()) {
            String slug = SlugUtils.slugify(requestedSlug);
            if (slug.isBlank()) {
                throw new IllegalArgumentException("Slug invalide");
            }
            if (exists.test(slug)) {
                throw new IllegalArgumentException("Ce slug est deja utilise : " + slug);
            }
            return slug;
        }
        return SlugUtils.uniqueSlug(name, exists);
    }
}
