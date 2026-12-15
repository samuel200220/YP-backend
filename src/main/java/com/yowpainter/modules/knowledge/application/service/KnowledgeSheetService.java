package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheetMedia;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheetSection;
import com.yowpainter.modules.knowledge.domain.model.SheetSearchCriteria;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.AuthorSummary;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.MediaRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SectionRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import com.yowpainter.shared.utils.SlugUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.pageRequest;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.requireActiveArtist;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.requireStatus;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.trimToNull;

/**
 * Cas d'utilisation des fiches de connaissance cote artiste (redaction, soumission,
 * archivage) et cote public (consultation des fiches publiees).
 */
@Service
@RequiredArgsConstructor
public class KnowledgeSheetService {

    static final int RELATED_LIMIT = 3;

    private final KnowledgeSheetRepositoryPort sheetRepository;
    private final KnowledgeTaxonomyService taxonomyService;
    private final KnowledgeSheetMapper mapper;
    private final KnowledgeAuthorResolver authorResolver;
    private final ObjectProvider<KnowledgeSheetDetailEnricher> detailEnrichers;

    // =====================================================================
    // Public
    // =====================================================================

    /**
     * Recherche dans les fiches publiees.
     *
     * @param sort "recent" (defaut), "popular" ou "title"
     */
    @Transactional(readOnly = true)
    public PageResponse<SheetResponse> searchPublished(String query, String categorySlug, KnowledgeLevel level,
                                                       String tagSlug, UUID authorId, String sort,
                                                       int page, int size) {
        SheetSearchCriteria criteria = SheetSearchCriteria.builder()
                .query(query)
                .statuses(List.of(ContentStatus.PUBLISHED))
                .categoryIds(categorySlug != null && !categorySlug.isBlank()
                        ? taxonomyService.collectCategoryAndDescendantIds(categorySlug)
                        : null)
                .level(level)
                .tagSlug(tagSlug)
                .authorId(authorId)
                .build();
        Map<UUID, AuthorSummary> cache = authorResolver.newCache();
        return PageResponse.of(
                sheetRepository.search(criteria, pageRequest(page, size, sort)),
                sheet -> mapper.toSummary(sheet, cache));
    }

    /**
     * Detail d'une fiche publiee. Incremente le compteur de vues si {@code countView}.
     */
    @Transactional
    public SheetResponse getPublishedBySlug(String slug, boolean countView) {
        KnowledgeSheet sheet = sheetRepository.findBySlug(slug)
                .filter(KnowledgeSheet::isPublished)
                .orElseThrow(() -> new IllegalArgumentException("Fiche introuvable : " + slug));
        if (countView) {
            sheetRepository.incrementViewCount(sheet.getId());
            sheet.setViewCount(sheet.getViewCount() + 1);
        }
        return toFullDetail(sheet, true);
    }

    // =====================================================================
    // Artiste
    // =====================================================================

    @Transactional(readOnly = true)
    public List<SheetResponse> listMine(Artist artist, ContentStatus status) {
        Map<UUID, AuthorSummary> cache = authorResolver.newCache();
        return sheetRepository.findByAuthorId(artist.getId()).stream()
                .filter(sheet -> status == null || sheet.getStatus() == status)
                .map(sheet -> mapper.toSummary(sheet, cache))
                .toList();
    }

    @Transactional(readOnly = true)
    public SheetResponse getMine(Artist artist, UUID id) {
        return toFullDetail(requireOwned(artist, id), false);
    }

    /** Cree une fiche en brouillon. */
    @Transactional
    public SheetResponse create(Artist artist, SheetRequest request) {
        KnowledgeSheet sheet = KnowledgeSheet.builder()
                .slug(SlugUtils.uniqueSlug(request.getTitle(), sheetRepository::existsBySlug))
                .authorId(artist.getId())
                .status(ContentStatus.DRAFT)
                .build();
        applyRequest(sheet, request);
        return toFullDetail(sheetRepository.save(sheet), false);
    }

    /**
     * Met a jour une fiche. Toute modification renvoie la fiche en brouillon :
     * une fiche publiee modifiee doit etre resoumise a moderation.
     */
    @Transactional
    public SheetResponse update(Artist artist, UUID id, SheetRequest request) {
        KnowledgeSheet sheet = requireOwned(artist, id);
        applyRequest(sheet, request);
        sheet.setStatus(ContentStatus.DRAFT);
        return toFullDetail(sheetRepository.save(sheet), false);
    }

    /**
     * DRAFT / REJECTED -> PUBLISHED. Reserve aux artistes dont le compte est valide : l'administrateur
     * les a deja verifies, leurs fiches ne repassent donc pas par la moderation. Il garde la suppression
     * et le traitement des signalements.
     */
    @Transactional
    public SheetResponse submit(Artist artist, UUID id) {
        KnowledgeSheet sheet = requireOwned(artist, id);
        requireActiveArtist(artist);
        requireStatus(sheet.getStatus(), "Une fiche", "soumise", ContentStatus.DRAFT, ContentStatus.REJECTED);
        validateFormatForSubmission(sheet);
        LocalDateTime now = LocalDateTime.now();
        sheet.setStatus(ContentStatus.PUBLISHED);
        sheet.setSubmittedAt(now);
        sheet.setPublishedAt(now);
        sheet.setRejectionReason(null);
        return toFullDetail(sheetRepository.save(sheet), false);
    }

    /** REVIEW -> DRAFT (l'auteur retire sa soumission). */
    @Transactional
    public SheetResponse withdraw(Artist artist, UUID id) {
        KnowledgeSheet sheet = requireOwned(artist, id);
        requireStatus(sheet.getStatus(), "Une fiche", "retiree de la moderation", ContentStatus.REVIEW);
        sheet.setStatus(ContentStatus.DRAFT);
        return toFullDetail(sheetRepository.save(sheet), false);
    }

    /** PUBLISHED -> ARCHIVED : la fiche disparait du catalogue public. */
    @Transactional
    public SheetResponse archive(Artist artist, UUID id) {
        KnowledgeSheet sheet = requireOwned(artist, id);
        requireStatus(sheet.getStatus(), "Une fiche", "archivee", ContentStatus.PUBLISHED);
        sheet.setStatus(ContentStatus.ARCHIVED);
        return toFullDetail(sheetRepository.save(sheet), false);
    }

    /**
     * ARCHIVED -> PUBLISHED. Le contenu n'a pas change depuis sa validation
     * (toute modification l'aurait renvoye en brouillon), il peut donc etre republie.
     */
    @Transactional
    public SheetResponse restore(Artist artist, UUID id) {
        KnowledgeSheet sheet = requireOwned(artist, id);
        requireStatus(sheet.getStatus(), "Une fiche", "restauree", ContentStatus.ARCHIVED);
        requireActiveArtist(artist);
        sheet.setStatus(ContentStatus.PUBLISHED);
        return toFullDetail(sheetRepository.save(sheet), false);
    }

    @Transactional
    public void delete(Artist artist, UUID id) {
        sheetRepository.delete(requireOwned(artist, id));
    }

    // =====================================================================
    // Partage avec les autres services du module
    // =====================================================================

    KnowledgeSheet requireSheet(UUID id) {
        return sheetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Fiche introuvable : " + id));
    }

    SheetResponse toFullDetail(KnowledgeSheet sheet, boolean publicView) {
        SheetResponse response = mapper.toDetail(sheet);
        response.setRelatedSheets(findRelated(sheet));
        detailEnrichers.orderedStream().forEach(enricher -> enricher.enrich(sheet, response, publicView));
        if (publicView) {
            response.setRejectionReason(null);
        }
        return response;
    }

    // =====================================================================
    // Interne
    // =====================================================================

    /**
     * Fiches liees : celles declarees (dans les deux sens), completees par des fiches
     * populaires de la meme categorie. Seules les fiches publiees sont proposees.
     */
    private List<SheetResponse> findRelated(KnowledgeSheet sheet) {
        Map<UUID, KnowledgeSheet> related = new LinkedHashMap<>();
        sheet.getRelatedSheets().stream()
                .filter(KnowledgeSheet::isPublished)
                .forEach(s -> related.put(s.getId(), s));
        if (sheet.getId() != null) {
            sheetRepository.findReferencing(sheet.getId()).stream()
                    .filter(KnowledgeSheet::isPublished)
                    .forEach(s -> related.putIfAbsent(s.getId(), s));
        }
        if (related.size() < RELATED_LIMIT && sheet.getCategory() != null && sheet.getId() != null) {
            sheetRepository.findPublishedInCategory(sheet.getCategory().getId(), sheet.getId(), RELATED_LIMIT)
                    .forEach(s -> related.putIfAbsent(s.getId(), s));
        }
        Map<UUID, AuthorSummary> cache = authorResolver.newCache();
        return related.values().stream()
                .filter(s -> !Objects.equals(s.getId(), sheet.getId()))
                .limit(Math.max(RELATED_LIMIT, sheet.getRelatedSheets().size()))
                .map(s -> mapper.toSummary(s, cache))
                .toList();
    }

    private void applyRequest(KnowledgeSheet sheet, SheetRequest request) {
        sheet.setTitle(request.getTitle().trim());
        sheet.setQuestion(request.getQuestion().trim());
        sheet.setSummary(trimToNull(request.getSummary()));
        sheet.setTool(trimToNull(request.getTool()));
        sheet.setReadingTimeMinutes(request.getReadingTimeMinutes());
        sheet.setLevel(request.getLevel());
        sheet.setCategory(taxonomyService.requireCategory(request.getCategoryId()));
        sheet.setCoverImageUrl(trimToNull(request.getCoverImageUrl()));
        if (request.getExercise() != null) {
            sheet.setExerciseJson(ExerciseSupport.toStoredJson(request.getExercise()));
        }
        sheet.setPigmentCode(trimToNull(request.getPigmentCode()));
        sheet.setSwatchColors(request.getSwatch() == null || request.getSwatch().isEmpty()
                ? null
                : String.join(",", request.getSwatch().stream().map(String::trim).filter(s -> !s.isEmpty()).toList()));

        sheet.getTags().clear();
        sheet.getTags().addAll(taxonomyService.resolveOrCreateTags(request.getTags()));

        List<KnowledgeSheetSection> sections = new ArrayList<>();
        if (request.getSections() != null) {
            for (SectionRequest section : request.getSections()) {
                sections.add(KnowledgeSheetSection.builder()
                        .label(trimToNull(section.getLabel()))
                        .title(section.getTitle().trim())
                        .body(KnowledgeSheetMapper.joinParagraphs(section.getParagraphs()))
                        .build());
            }
        }
        sheet.replaceSections(sections);

        List<KnowledgeSheetMedia> media = new ArrayList<>();
        if (request.getMedia() != null) {
            for (MediaRequest item : request.getMedia()) {
                media.add(KnowledgeSheetMedia.builder()
                        .url(item.getUrl().trim())
                        .mediaType(item.getMediaType())
                        .caption(trimToNull(item.getCaption()))
                        .build());
            }
        }
        sheet.replaceMedia(media);

        sheet.getRelatedSheets().clear();
        sheet.getRelatedSheets().addAll(resolveRelatedSheets(sheet, request.getRelatedSheetIds()));
    }

    /** Une fiche ne peut etre liee qu'a des fiches publiees ou appartenant au meme auteur. */
    private Set<KnowledgeSheet> resolveRelatedSheets(KnowledgeSheet sheet, List<UUID> ids) {
        Set<KnowledgeSheet> result = new LinkedHashSet<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        Set<UUID> wanted = new LinkedHashSet<>(ids);
        wanted.remove(sheet.getId());
        List<KnowledgeSheet> found = sheetRepository.findAllById(wanted);
        if (found.size() != wanted.size()) {
            throw new IllegalArgumentException("Fiche liee introuvable");
        }
        for (KnowledgeSheet candidate : found) {
            if (!candidate.isPublished() && !Objects.equals(candidate.getAuthorId(), sheet.getAuthorId())) {
                throw new IllegalArgumentException("Impossible de lier une fiche non publiee d'un autre auteur");
            }
            result.add(candidate);
        }
        return result;
    }

    /** Format impose par le cahier des charges : titre, categorie, corps et tags. */
    private void validateFormatForSubmission(KnowledgeSheet sheet) {
        boolean hasBody = sheet.getSections().stream().anyMatch(s -> s.getBody() != null && !s.getBody().isBlank())
                || (sheet.getSummary() != null && !sheet.getSummary().isBlank());
        if (!hasBody) {
            throw new IllegalArgumentException("La fiche doit contenir un resume ou au moins une section redigee avant soumission");
        }
        if (sheet.getTags().isEmpty()) {
            throw new IllegalArgumentException("La fiche doit comporter au moins un tag avant soumission");
        }
        if (ExerciseSupport.fromStoredJson(sheet.getExerciseJson()).isEmpty()) {
            throw new IllegalArgumentException("La fiche doit comporter un devoir en rapport avec son contenu avant publication");
        }
    }

    private KnowledgeSheet requireOwned(Artist artist, UUID id) {
        KnowledgeSheet sheet = requireSheet(id);
        if (!Objects.equals(sheet.getAuthorId(), artist.getId())) {
            throw new IllegalArgumentException("Cette fiche n'appartient pas a votre compte");
        }
        return sheet;
    }




}
