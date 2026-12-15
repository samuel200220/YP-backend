package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgePermissionException;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeTag;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SectionRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KnowledgeSheetServiceTest {

    @Mock private KnowledgeSheetRepositoryPort sheetRepository;
    @Mock private KnowledgeTaxonomyService taxonomyService;
    @Mock private AppUserRepositoryPort appUserRepository;
    @Mock private ObjectProvider<KnowledgeSheetDetailEnricher> enrichers;

    private KnowledgeSheetService service;
    private Artist artist;
    private KnowledgeCategory category;

    @BeforeEach
    void setUp() {
        KnowledgeAuthorResolver authorResolver = new KnowledgeAuthorResolver(appUserRepository);
        service = new KnowledgeSheetService(sheetRepository, taxonomyService,
                new KnowledgeSheetMapper(authorResolver), authorResolver, enrichers);

        artist = new Artist();
        artist.setId(UUID.randomUUID());
        artist.setArtistName("Marie Durand");
        artist.setSlug("marie-durand");
        artist.setStatus("ACTIVE");

        category = KnowledgeCategory.builder().id(UUID.randomUUID()).name("Technique").slug("technique").build();

        lenient().when(enrichers.orderedStream()).thenReturn(Stream.empty());
        lenient().when(appUserRepository.findById(any())).thenReturn(Optional.of(artist));
        lenient().when(sheetRepository.save(any(KnowledgeSheet.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(taxonomyService.requireCategory(category.getId())).thenReturn(category);
    }

    @Test
    void createStoresDraftWithUniqueSlugAndResolvedTags() {
        when(sheetRepository.existsBySlug("le-glacis")).thenReturn(true);
        when(sheetRepository.existsBySlug("le-glacis-2")).thenReturn(false);
        KnowledgeTag tag = KnowledgeTag.builder().id(UUID.randomUUID()).name("huile").slug("huile").build();
        when(taxonomyService.resolveOrCreateTags(anyList())).thenReturn(new ArrayList<>(List.of(tag)));

        SheetResponse response = service.create(artist, validRequest());

        assertThat(response.getSlug()).isEqualTo("le-glacis-2");
        assertThat(response.getStatus()).isEqualTo(ContentStatus.DRAFT);
        assertThat(response.getTags()).extracting("slug").containsExactly("huile");
        assertThat(response.getAuthor().getName()).isEqualTo("Marie Durand");
        assertThat(response.getSections()).hasSize(1);
        assertThat(response.getSections().get(0).getParagraphs()).containsExactly("Premier paragraphe.", "Second paragraphe.");
    }

    @Test
    void submitRequiresValidatedArtistAccount() {
        artist.setStatus("ORGANIZATION_VALIDATION_REQUIRED");
        KnowledgeSheet sheet = ownedSheet(ContentStatus.DRAFT, true);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        assertThatThrownBy(() -> service.submit(artist, sheet.getId()))
                .isInstanceOf(KnowledgePermissionException.class);
    }

    @Test
    void submitRequiresAtLeastOneTag() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.DRAFT, false);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        assertThatThrownBy(() -> service.submit(artist, sheet.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("tag");
    }

    @Test
    void validatedArtistPublishesDirectly() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.REJECTED, true);
        sheet.setRejectionReason("Sources manquantes");
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        SheetResponse response = service.submit(artist, sheet.getId());

        assertThat(response.getStatus()).isEqualTo(ContentStatus.PUBLISHED);
        assertThat(sheet.getSubmittedAt()).isNotNull();
        assertThat(sheet.getPublishedAt()).isNotNull();
        assertThat(sheet.getRejectionReason()).isNull();
    }

    @Test
    void submittingPublishedSheetIsAWorkflowError() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.PUBLISHED, true);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        assertThatThrownBy(() -> service.submit(artist, sheet.getId()))
                .isInstanceOf(KnowledgeWorkflowException.class);
    }

    @Test
    void editingPublishedSheetSendsItBackToDraft() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.PUBLISHED, true);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));
        when(taxonomyService.resolveOrCreateTags(anyList())).thenReturn(new ArrayList<>());

        SheetResponse response = service.update(artist, sheet.getId(), validRequest());

        assertThat(response.getStatus()).isEqualTo(ContentStatus.DRAFT);
    }

    @Test
    void artistCannotModifyAnotherArtistsSheet() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.DRAFT, true);
        sheet.setAuthorId(UUID.randomUUID());
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        assertThatThrownBy(() -> service.update(artist, sheet.getId(), validRequest()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("n'appartient pas");
        verify(sheetRepository, never()).save(any());
    }

    @Test
    void archiveOnlyAppliesToPublishedSheets() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.REVIEW, true);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        assertThatThrownBy(() -> service.archive(artist, sheet.getId()))
                .isInstanceOf(KnowledgeWorkflowException.class);
    }

    @Test
    void publicDetailHidesUnpublishedSheets() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.REVIEW, true);
        when(sheetRepository.findBySlug(anyString())).thenReturn(Optional.of(sheet));

        assertThatThrownBy(() -> service.getPublishedBySlug("le-glacis", true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("introuvable");
        verify(sheetRepository, never()).incrementViewCount(any());
    }

    @Test
    void publicDetailCountsViewAndHidesRejectionReason() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.PUBLISHED, true);
        sheet.setRejectionReason("ancien motif");
        when(sheetRepository.findBySlug("le-glacis")).thenReturn(Optional.of(sheet));
        when(sheetRepository.findReferencing(sheet.getId())).thenReturn(List.of());
        when(sheetRepository.findPublishedInCategory(any(), any(), any(Integer.class))).thenReturn(List.of());

        SheetResponse response = service.getPublishedBySlug("le-glacis", true);

        verify(sheetRepository).incrementViewCount(sheet.getId());
        assertThat(response.getViewCount()).isEqualTo(1);
        assertThat(response.getRejectionReason()).isNull();
    }

    private SheetRequest validRequest() {
        return SheetRequest.builder()
                .title("Le glacis")
                .question("Qu'est-ce que le glacis ?")
                .summary("Superposition de couches transparentes.")
                .level(KnowledgeLevel.INTERMEDIATE)
                .categoryId(category.getId())
                .tags(List.of("huile"))
                .sections(List.of(SectionRequest.builder()
                        .label("Definition")
                        .title("Principe")
                        .paragraphs(List.of("Premier paragraphe.", "Second paragraphe."))
                        .build()))
                .build();
    }

    private KnowledgeSheet ownedSheet(ContentStatus status, boolean withTag) {
        KnowledgeSheet sheet = KnowledgeSheet.builder()
                .id(UUID.randomUUID())
                .slug("le-glacis")
                .title("Le glacis")
                .question("Qu'est-ce que le glacis ?")
                .summary("Resume")
                .level(KnowledgeLevel.INTERMEDIATE)
                .category(category)
                .authorId(artist.getId())
                .status(status)
                .exerciseJson("{\"kind\":\"DRAWING\",\"title\":\"t\",\"instructions\":\"a\",\"criteria\":[\"a\"],\"colors\":[],\"minItems\":0}")
                .build();
        if (withTag) {
            sheet.getTags().add(KnowledgeTag.builder().id(UUID.randomUUID()).name("huile").slug("huile").build());
        }
        return sheet;
    }

    @Test
    void publishingRequiresAnExerciseRelatedToTheSheet() {
        KnowledgeSheet sheet = ownedSheet(ContentStatus.DRAFT, true);
        sheet.setExerciseJson(null);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        assertThatThrownBy(() -> service.submit(artist, sheet.getId()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("devoir");
    }
}
