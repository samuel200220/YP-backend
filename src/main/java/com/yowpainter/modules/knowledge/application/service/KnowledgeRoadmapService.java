package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmapStep;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.RoadmapSearchCriteria;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.AuthorSummary;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapStepRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapStepResponse;
import com.yowpainter.shared.utils.SlugUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.pageRequest;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.requireActiveArtist;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.requireStatus;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.trimToNull;

/**
 * Cas d'utilisation des roadmaps (parcours d'apprentissage) : redaction et cycle de vie
 * cote artiste, consultation des roadmaps publiees cote public.
 */
@Service
@RequiredArgsConstructor
public class KnowledgeRoadmapService {

    private static final String LABEL = "Une roadmap";

    private final KnowledgeRoadmapRepositoryPort roadmapRepository;
    private final KnowledgeSheetRepositoryPort sheetRepository;
    private final KnowledgeTaxonomyService taxonomyService;
    private final KnowledgeSheetMapper sheetMapper;
    private final KnowledgeAuthorResolver authorResolver;

    // =====================================================================
    // Public
    // =====================================================================

    @Transactional(readOnly = true)
    public PageResponse<RoadmapResponse> searchPublished(String query, String categorySlug, KnowledgeLevel level,
                                                         UUID authorId, String sort, int page, int size) {
        RoadmapSearchCriteria criteria = RoadmapSearchCriteria.builder()
                .query(query)
                .statuses(List.of(ContentStatus.PUBLISHED))
                .categoryIds(categorySlug != null && !categorySlug.isBlank()
                        ? taxonomyService.collectCategoryAndDescendantIds(categorySlug)
                        : null)
                .level(level)
                .authorId(authorId)
                .build();
        Map<UUID, AuthorSummary> cache = authorResolver.newCache();
        return PageResponse.of(
                roadmapRepository.search(criteria, pageRequest(page, size, sort)),
                roadmap -> toSummary(roadmap, cache, true));
    }

    /** Detail d'une roadmap publiee ; seules les fiches publiees sont exposees. */
    @Transactional
    public RoadmapResponse getPublishedBySlug(String slug, boolean countView) {
        KnowledgeRoadmap roadmap = roadmapRepository.findBySlug(slug)
                .filter(KnowledgeRoadmap::isPublished)
                .orElseThrow(() -> new IllegalArgumentException("Roadmap introuvable : " + slug));
        if (countView) {
            roadmapRepository.incrementViewCount(roadmap.getId());
            roadmap.setViewCount(roadmap.getViewCount() + 1);
        }
        RoadmapResponse response = toDetail(roadmap, true);
        response.setRejectionReason(null);
        return response;
    }

    // =====================================================================
    // Artiste
    // =====================================================================

    @Transactional(readOnly = true)
    public List<RoadmapResponse> listMine(Artist artist, ContentStatus status) {
        Map<UUID, AuthorSummary> cache = authorResolver.newCache();
        return roadmapRepository.findByAuthorId(artist.getId()).stream()
                .filter(roadmap -> status == null || roadmap.getStatus() == status)
                .map(roadmap -> toSummary(roadmap, cache, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public RoadmapResponse getMine(Artist artist, UUID id) {
        return toDetail(requireOwned(artist, id), false);
    }

    @Transactional
    public RoadmapResponse create(Artist artist, RoadmapRequest request) {
        KnowledgeRoadmap roadmap = KnowledgeRoadmap.builder()
                .slug(SlugUtils.uniqueSlug(request.getTitle(), roadmapRepository::existsBySlug))
                .authorId(artist.getId())
                .status(ContentStatus.DRAFT)
                .build();
        applyRequest(roadmap, request);
        return toDetail(roadmapRepository.save(roadmap), false);
    }

    /** Toute modification renvoie la roadmap en brouillon (resoumission obligatoire). */
    @Transactional
    public RoadmapResponse update(Artist artist, UUID id, RoadmapRequest request) {
        KnowledgeRoadmap roadmap = requireOwned(artist, id);
        applyRequest(roadmap, request);
        roadmap.setStatus(ContentStatus.DRAFT);
        return toDetail(roadmapRepository.save(roadmap), false);
    }

    /**
     * DRAFT / REJECTED -> REVIEW. Toutes les fiches referencees doivent deja etre publiees,
     * pour qu'un visiteur ne tombe jamais sur une etape vide.
     */
    @Transactional
    public RoadmapResponse submit(Artist artist, UUID id) {
        KnowledgeRoadmap roadmap = requireOwned(artist, id);
        requireActiveArtist(artist);
        requireStatus(roadmap.getStatus(), LABEL, "soumise", ContentStatus.DRAFT, ContentStatus.REJECTED);
        validateForSubmission(roadmap);
        // Artiste valide : publication directe (voir KnowledgeSheetService#submit).
        LocalDateTime now = LocalDateTime.now();
        roadmap.setStatus(ContentStatus.PUBLISHED);
        roadmap.setSubmittedAt(now);
        roadmap.setPublishedAt(now);
        roadmap.setRejectionReason(null);
        return toDetail(roadmapRepository.save(roadmap), false);
    }

    @Transactional
    public RoadmapResponse withdraw(Artist artist, UUID id) {
        KnowledgeRoadmap roadmap = requireOwned(artist, id);
        requireStatus(roadmap.getStatus(), LABEL, "retiree de la moderation", ContentStatus.REVIEW);
        roadmap.setStatus(ContentStatus.DRAFT);
        return toDetail(roadmapRepository.save(roadmap), false);
    }

    @Transactional
    public RoadmapResponse archive(Artist artist, UUID id) {
        KnowledgeRoadmap roadmap = requireOwned(artist, id);
        requireStatus(roadmap.getStatus(), LABEL, "archivee", ContentStatus.PUBLISHED);
        roadmap.setStatus(ContentStatus.ARCHIVED);
        return toDetail(roadmapRepository.save(roadmap), false);
    }

    @Transactional
    public RoadmapResponse restore(Artist artist, UUID id) {
        KnowledgeRoadmap roadmap = requireOwned(artist, id);
        requireStatus(roadmap.getStatus(), LABEL, "restauree", ContentStatus.ARCHIVED);
        requireActiveArtist(artist);
        roadmap.setStatus(ContentStatus.PUBLISHED);
        return toDetail(roadmapRepository.save(roadmap), false);
    }

    @Transactional
    public void delete(Artist artist, UUID id) {
        roadmapRepository.delete(requireOwned(artist, id));
    }

    // =====================================================================
    // Partage avec les autres services du module
    // =====================================================================

    KnowledgeRoadmap requireRoadmap(UUID id) {
        return roadmapRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Roadmap introuvable : " + id));
    }

    RoadmapResponse toSummary(KnowledgeRoadmap roadmap, Map<UUID, AuthorSummary> authorCache, boolean publicView) {
        int sheetCount = publicView
                ? (int) roadmap.getSteps().stream()
                        .flatMap(step -> step.getSheets().stream())
                        .filter(KnowledgeSheet::isPublished)
                        .count()
                : roadmap.countSheetReferences();
        return RoadmapResponse.builder()
                .id(roadmap.getId())
                .slug(roadmap.getSlug())
                .title(roadmap.getTitle())
                .summary(roadmap.getSummary())
                .audience(roadmap.getAudience())
                .durationLabel(roadmap.getDurationLabel())
                .level(roadmap.getLevel())
                .category(sheetMapper.toCategorySummary(roadmap.getCategory()))
                .author(authorResolver.resolve(roadmap.getAuthorId(), authorCache))
                .status(roadmap.getStatus())
                .viewCount(roadmap.getViewCount())
                .coverImageUrl(com.yowpainter.shared.utils.UrlSanitizer.sanitizeFileUrl(roadmap.getCoverImageUrl()))
                .stepCount(roadmap.getSteps().size())
                .sheetCount(sheetCount)
                .publishedAt(roadmap.getPublishedAt())
                .updatedAt(roadmap.getUpdatedAt())
                .build();
    }

    RoadmapResponse toDetail(KnowledgeRoadmap roadmap, boolean publicView) {
        Map<UUID, AuthorSummary> cache = authorResolver.newCache();
        RoadmapResponse response = toSummary(roadmap, cache, publicView);
        response.setSteps(roadmap.getSteps().stream()
                .map(step -> RoadmapStepResponse.builder()
                        .position(step.getPosition())
                        .title(step.getTitle())
                        .description(step.getDescription())
                        .sheets(step.getSheets().stream()
                                .filter(sheet -> !publicView || sheet.isPublished())
                                .map(sheet -> sheetMapper.toSummary(sheet, cache))
                                .toList())
                        .build())
                .toList());
        ExerciseSupport.fromStoredJson(roadmap.getExerciseJson()).ifPresent(response::setExercise);
        response.setRejectionReason(roadmap.getRejectionReason());
        response.setSubmittedAt(roadmap.getSubmittedAt());
        response.setReviewedAt(roadmap.getReviewedAt());
        response.setCreatedAt(roadmap.getCreatedAt());
        return response;
    }

    // =====================================================================
    // Interne
    // =====================================================================

    private void applyRequest(KnowledgeRoadmap roadmap, RoadmapRequest request) {
        roadmap.setTitle(request.getTitle().trim());
        roadmap.setSummary(trimToNull(request.getSummary()));
        roadmap.setAudience(trimToNull(request.getAudience()));
        roadmap.setDurationLabel(trimToNull(request.getDurationLabel()));
        roadmap.setLevel(request.getLevel());
        roadmap.setCategory(request.getCategoryId() != null ? taxonomyService.requireCategory(request.getCategoryId()) : null);
        roadmap.setCoverImageUrl(trimToNull(request.getCoverImageUrl()));
        if (request.getExercise() != null) {
            roadmap.setExerciseJson(ExerciseSupport.toStoredJson(request.getExercise()));
        }

        Map<UUID, KnowledgeSheet> sheetsById = loadReferencedSheets(roadmap.getAuthorId(), request.getSteps());
        List<KnowledgeRoadmapStep> steps = new ArrayList<>();
        for (RoadmapStepRequest stepRequest : request.getSteps()) {
            List<KnowledgeSheet> stepSheets = new ArrayList<>();
            if (stepRequest.getSheetIds() != null) {
                // LinkedHashSet : conserve l'ordre et ignore les doublons dans une meme etape
                for (UUID sheetId : new LinkedHashSet<>(stepRequest.getSheetIds())) {
                    stepSheets.add(sheetsById.get(sheetId));
                }
            }
            steps.add(KnowledgeRoadmapStep.builder()
                    .title(stepRequest.getTitle().trim())
                    .description(trimToNull(stepRequest.getDescription()))
                    .sheets(stepSheets)
                    .build());
        }
        roadmap.replaceSteps(steps);
    }

    /**
     * Charge toutes les fiches referencees. Une roadmap ne peut citer que des fiches publiees
     * ou des fiches de son propre auteur (en cours de redaction).
     */
    private Map<UUID, KnowledgeSheet> loadReferencedSheets(UUID authorId, List<RoadmapStepRequest> steps) {
        Set<UUID> ids = steps.stream()
                .filter(step -> step.getSheetIds() != null)
                .flatMap(step -> step.getSheetIds().stream())
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, KnowledgeSheet> found = sheetRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(KnowledgeSheet::getId, Function.identity()));
        for (UUID id : ids) {
            KnowledgeSheet sheet = found.get(id);
            if (sheet == null) {
                throw new IllegalArgumentException("Fiche introuvable : " + id);
            }
            if (!sheet.isPublished() && !Objects.equals(sheet.getAuthorId(), authorId)) {
                throw new IllegalArgumentException("La fiche \"" + sheet.getTitle()
                        + "\" n'est pas publiee : une roadmap ne peut citer que des fiches publiees ou les votres");
            }
        }
        return found;
    }

    private void validateForSubmission(KnowledgeRoadmap roadmap) {
        if (roadmap.getSteps().isEmpty()) {
            throw new IllegalArgumentException("Ajoutez au moins une etape avant soumission");
        }
        if (roadmap.countSheetReferences() == 0) {
            throw new IllegalArgumentException("La roadmap doit referencer au moins une fiche avant soumission");
        }
        List<String> unpublished = roadmap.getSteps().stream()
                .flatMap(step -> step.getSheets().stream())
                .filter(sheet -> !sheet.isPublished())
                .map(KnowledgeSheet::getTitle)
                .distinct()
                .toList();
        if (!unpublished.isEmpty()) {
            throw new IllegalArgumentException("Ces fiches doivent etre publiees avant de soumettre la roadmap : "
                    + String.join(", ", unpublished));
        }
    }

    private KnowledgeRoadmap requireOwned(Artist artist, UUID id) {
        KnowledgeRoadmap roadmap = requireRoadmap(id);
        if (!Objects.equals(roadmap.getAuthorId(), artist.getId())) {
            throw new IllegalArgumentException("Cette roadmap n'appartient pas a votre compte");
        }
        return roadmap;
    }
}
