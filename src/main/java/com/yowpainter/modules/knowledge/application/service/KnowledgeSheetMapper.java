package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheetSection;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeTag;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.AuthorSummary;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.CategorySummary;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.MediaResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SectionResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.TagResponse;
import com.yowpainter.shared.utils.UrlSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KnowledgeSheetMapper {

    private final KnowledgeAuthorResolver authorResolver;

    /** Vue resumee (cartes de liste). */
    public SheetResponse toSummary(KnowledgeSheet sheet, Map<UUID, AuthorSummary> authorCache) {
        return SheetResponse.builder()
                .id(sheet.getId())
                .slug(sheet.getSlug())
                .title(sheet.getTitle())
                .question(sheet.getQuestion())
                .summary(sheet.getSummary())
                .tool(sheet.getTool())
                .readingTimeMinutes(sheet.getReadingTimeMinutes())
                .level(sheet.getLevel())
                .category(toCategorySummary(sheet.getCategory()))
                .tags(sheet.getTags().stream()
                        .sorted(Comparator.comparing(KnowledgeTag::getName, String.CASE_INSENSITIVE_ORDER))
                        .map(tag -> TagResponse.builder().id(tag.getId()).name(tag.getName()).slug(tag.getSlug()).build())
                        .toList())
                .author(authorResolver.resolve(sheet.getAuthorId(), authorCache))
                .status(sheet.getStatus())
                .viewCount(sheet.getViewCount())
                .coverImageUrl(UrlSanitizer.sanitizeFileUrl(sheet.getCoverImageUrl()))
                .pigmentCode(sheet.getPigmentCode())
                .swatch(splitSwatch(sheet.getSwatchColors()))
                .publishedAt(sheet.getPublishedAt())
                .updatedAt(sheet.getUpdatedAt())
                .build();
    }

    /** Vue detail ; les fiches liees et roadmaps sont ajoutees par l'appelant. */
    public SheetResponse toDetail(KnowledgeSheet sheet) {
        SheetResponse response = toSummary(sheet, authorResolver.newCache());
        response.setSections(sheet.getSections().stream().map(this::toSectionResponse).toList());
        response.setMedia(sheet.getMedia().stream()
                .map(m -> MediaResponse.builder()
                        .id(m.getId())
                        .url(UrlSanitizer.sanitizeFileUrl(m.getUrl()))
                        .mediaType(m.getMediaType())
                        .caption(m.getCaption())
                        .build())
                .toList());
        ExerciseSupport.fromStoredJson(sheet.getExerciseJson()).ifPresent(response::setExercise);
        response.setRejectionReason(sheet.getRejectionReason());
        response.setSubmittedAt(sheet.getSubmittedAt());
        response.setReviewedAt(sheet.getReviewedAt());
        response.setCreatedAt(sheet.getCreatedAt());
        return response;
    }

    public CategorySummary toCategorySummary(KnowledgeCategory category) {
        if (category == null) {
            return null;
        }
        return CategorySummary.builder().id(category.getId()).name(category.getName()).slug(category.getSlug()).build();
    }

    private SectionResponse toSectionResponse(KnowledgeSheetSection section) {
        return SectionResponse.builder()
                .label(section.getLabel())
                .title(section.getTitle())
                .paragraphs(splitParagraphs(section.getBody()))
                .build();
    }

    static List<String> splitParagraphs(String body) {
        if (body == null || body.isBlank()) {
            return List.of();
        }
        return Arrays.stream(body.split("\\n\\s*\\n"))
                .map(String::trim)
                .filter(p -> !p.isEmpty())
                .toList();
    }

    static String joinParagraphs(List<String> paragraphs) {
        if (paragraphs == null) {
            return null;
        }
        return String.join("\n\n", paragraphs.stream()
                .filter(p -> p != null && !p.isBlank())
                .map(String::trim)
                .toList());
    }

    static List<String> splitSwatch(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return Arrays.stream(raw.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
