package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgePermissionException;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmapStep;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapStepRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KnowledgeRoadmapServiceTest {

    @Mock private KnowledgeRoadmapRepositoryPort roadmapRepository;
    @Mock private KnowledgeSheetRepositoryPort sheetRepository;
    @Mock private KnowledgeTaxonomyService taxonomyService;
    @Mock private AppUserRepositoryPort appUserRepository;

    private KnowledgeRoadmapService service;
    private Artist artist;
    private KnowledgeCategory category;

    @BeforeEach
    void setUp() {
        KnowledgeAuthorResolver authorResolver = new KnowledgeAuthorResolver(appUserRepository);
        service = new KnowledgeRoadmapService(roadmapRepository, sheetRepository, taxonomyService,
                new KnowledgeSheetMapper(authorResolver), authorResolver);

        artist = new Artist();
        artist.setId(UUID.randomUUID());
        artist.setArtistName("Marie Durand");
        artist.setStatus("ACTIVE");
        category = KnowledgeCategory.builder().id(UUID.randomUUID()).name("Peinture").slug("peinture").build();

        lenient().when(appUserRepository.findById(any())).thenReturn(Optional.of(artist));
        lenient().when(roadmapRepository.save(any(KnowledgeRoadmap.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(roadmapRepository.existsBySlug(any())).thenReturn(false);
    }

    @Test
    void createKeepsStepOrderAndIgnoresDuplicateSheetsInAStep() {
        KnowledgeSheet gesso = sheet("Gesso", ContentStatus.PUBLISHED, UUID.randomUUID());
        KnowledgeSheet glacis = sheet("Glacis", ContentStatus.PUBLISHED, UUID.randomUUID());
        when(sheetRepository.findAllById(anyCollection())).thenReturn(List.of(gesso, glacis));

        RoadmapResponse response = service.create(artist, request(
                step("Preparer la toile", gesso.getId(), gesso.getId()),
                step("Poser les couleurs", glacis.getId())));

        assertThat(response.getStatus()).isEqualTo(ContentStatus.DRAFT);
        assertThat(response.getSlug()).isEqualTo("debuter-a-l-huile");
        assertThat(response.getStepCount()).isEqualTo(2);
        assertThat(response.getSteps()).extracting("title").containsExactly("Preparer la toile", "Poser les couleurs");
        assertThat(response.getSteps().get(0).getSheets()).extracting("title").containsExactly("Gesso");
        assertThat(response.getSheetCount()).isEqualTo(2);
    }

    @Test
    void cannotReferenceAnotherAuthorsUnpublishedSheet() {
        KnowledgeSheet foreignDraft = sheet("Brouillon d'autrui", ContentStatus.DRAFT, UUID.randomUUID());
        when(sheetRepository.findAllById(anyCollection())).thenReturn(List.of(foreignDraft));

        assertThatThrownBy(() -> service.create(artist, request(step("Etape", foreignDraft.getId()))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("n'est pas publiee");
        verify(roadmapRepository, never()).save(any());
    }

    @Test
    void unknownSheetIsRejected() {
        when(sheetRepository.findAllById(anyCollection())).thenReturn(List.of());

        assertThatThrownBy(() -> service.create(artist, request(step("Etape", UUID.randomUUID()))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("introuvable");
    }

    @Test
    void submitRequiresAllReferencedSheetsToBePublished() {
        KnowledgeSheet ownDraft = sheet("Ma fiche en cours", ContentStatus.REVIEW, artist.getId());
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.DRAFT, ownDraft);
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        assertThatThrownBy(() -> service.submit(artist, roadmap.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ma fiche en cours");
    }

    @Test
    void submitRequiresAtLeastOneSheet() {
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.DRAFT);
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        assertThatThrownBy(() -> service.submit(artist, roadmap.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("au moins une fiche");
    }

    @Test
    void submitRequiresValidatedArtist() {
        artist.setStatus("REJECTED");
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.DRAFT,
                sheet("Glacis", ContentStatus.PUBLISHED, UUID.randomUUID()));
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        assertThatThrownBy(() -> service.submit(artist, roadmap.getId()))
                .isInstanceOf(KnowledgePermissionException.class);
    }

    @Test
    void validatedArtistPublishesRoadmapDirectly() {
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.REJECTED,
                sheet("Glacis", ContentStatus.PUBLISHED, UUID.randomUUID()));
        roadmap.setRejectionReason("Etapes trop vagues");
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        RoadmapResponse response = service.submit(artist, roadmap.getId());

        assertThat(response.getStatus()).isEqualTo(ContentStatus.PUBLISHED);
        assertThat(roadmap.getSubmittedAt()).isNotNull();
        assertThat(roadmap.getPublishedAt()).isNotNull();
        assertThat(roadmap.getRejectionReason()).isNull();
    }

    @Test
    void restoreOnlyAppliesToArchivedRoadmaps() {
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.DRAFT);
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        assertThatThrownBy(() -> service.restore(artist, roadmap.getId()))
                .isInstanceOf(KnowledgeWorkflowException.class);
    }

    @Test
    void editingPublishedRoadmapSendsItBackToDraft() {
        KnowledgeSheet glacis = sheet("Glacis", ContentStatus.PUBLISHED, UUID.randomUUID());
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.PUBLISHED, glacis);
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));
        when(sheetRepository.findAllById(anyCollection())).thenReturn(List.of(glacis));

        RoadmapResponse response = service.update(artist, roadmap.getId(), request(step("Etape", glacis.getId())));

        assertThat(response.getStatus()).isEqualTo(ContentStatus.DRAFT);
    }

    @Test
    void artistCannotModifyAnotherArtistsRoadmap() {
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.DRAFT);
        roadmap.setAuthorId(UUID.randomUUID());
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        assertThatThrownBy(() -> service.delete(artist, roadmap.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("n'appartient pas");
        verify(roadmapRepository, never()).delete(any());
    }

    @Test
    void publicDetailHidesSheetsThatAreNoLongerPublished() {
        KnowledgeSheet published = sheet("Glacis", ContentStatus.PUBLISHED, UUID.randomUUID());
        KnowledgeSheet archived = sheet("Ancienne fiche", ContentStatus.ARCHIVED, UUID.randomUUID());
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.PUBLISHED, published, archived);
        when(roadmapRepository.findBySlug("debuter")).thenReturn(Optional.of(roadmap));

        RoadmapResponse response = service.getPublishedBySlug("debuter", true);

        verify(roadmapRepository).incrementViewCount(roadmap.getId());
        assertThat(response.getSteps().get(0).getSheets()).extracting("title").containsExactly("Glacis");
        assertThat(response.getSheetCount()).isEqualTo(1);
    }

    @Test
    void publicDetailHidesUnpublishedRoadmaps() {
        KnowledgeRoadmap roadmap = ownedRoadmap(ContentStatus.REVIEW);
        when(roadmapRepository.findBySlug("debuter")).thenReturn(Optional.of(roadmap));

        assertThatThrownBy(() -> service.getPublishedBySlug("debuter", true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("introuvable");
    }

    // ------------------------------------------------------------------ helpers

    private RoadmapRequest request(RoadmapStepRequest... steps) {
        return RoadmapRequest.builder()
                .title("Debuter a l'huile")
                .summary("Premier parcours")
                .level(KnowledgeLevel.BEGINNER)
                .steps(List.of(steps))
                .build();
    }

    private RoadmapStepRequest step(String title, UUID... sheetIds) {
        return RoadmapStepRequest.builder().title(title).sheetIds(List.of(sheetIds)).build();
    }

    private KnowledgeSheet sheet(String title, ContentStatus status, UUID authorId) {
        return KnowledgeSheet.builder()
                .id(UUID.randomUUID())
                .slug(title.toLowerCase().replace(' ', '-'))
                .title(title)
                .question("Question ?")
                .level(KnowledgeLevel.BEGINNER)
                .category(category)
                .authorId(authorId)
                .status(status)
                .build();
    }

    private KnowledgeRoadmap ownedRoadmap(ContentStatus status, KnowledgeSheet... sheets) {
        KnowledgeRoadmap roadmap = KnowledgeRoadmap.builder()
                .id(UUID.randomUUID())
                .slug("debuter")
                .title("Debuter")
                .level(KnowledgeLevel.BEGINNER)
                .authorId(artist.getId())
                .status(status)
                .build();
        roadmap.replaceSteps(List.of(KnowledgeRoadmapStep.builder()
                .title("Etape 1")
                .sheets(new ArrayList<>(List.of(sheets)))
                .build()));
        return roadmap;
    }
}
