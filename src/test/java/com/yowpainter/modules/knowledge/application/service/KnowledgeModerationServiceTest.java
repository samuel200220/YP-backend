package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeLevel;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmapStep;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.BatchModerationRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.BatchModerationResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ModerationQueueResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import com.yowpainter.modules.notification.application.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeModerationServiceTest {

    @Mock private KnowledgeSheetRepositoryPort sheetRepository;
    @Mock private KnowledgeRoadmapRepositoryPort roadmapRepository;
    @Mock private KnowledgeTaxonomyService taxonomyService;
    @Mock private AppUserRepositoryPort appUserRepository;
    @Mock private ObjectProvider<KnowledgeSheetDetailEnricher> enrichers;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;

    private KnowledgeModerationService service;
    private AppUser admin;
    private Artist author;
    private KnowledgeCategory category;

    @BeforeEach
    void setUp() {
        KnowledgeAuthorResolver authorResolver = new KnowledgeAuthorResolver(appUserRepository);
        KnowledgeSheetMapper mapper = new KnowledgeSheetMapper(authorResolver);
        KnowledgeSheetService sheetService = new KnowledgeSheetService(
                sheetRepository, taxonomyService, mapper, authorResolver, enrichers);
        KnowledgeRoadmapService roadmapService = new KnowledgeRoadmapService(
                roadmapRepository, sheetRepository, taxonomyService, mapper, authorResolver);
        service = new KnowledgeModerationService(sheetRepository, roadmapRepository, sheetService, roadmapService,
                mapper, authorResolver, auditLogService, notificationService);

        admin = AppUser.builder().id(UUID.randomUUID()).email("admin@example.test").build();
        author = new Artist();
        author.setId(UUID.randomUUID());
        author.setArtistName("Marie Durand");
        author.setSlug("marie-durand");
        author.setStatus("ACTIVE");
        category = KnowledgeCategory.builder().id(UUID.randomUUID()).name("Technique").slug("technique").build();

        lenient().when(enrichers.orderedStream()).thenReturn(Stream.empty());
        lenient().when(appUserRepository.findById(any())).thenReturn(Optional.of(author));
        lenient().when(sheetRepository.save(any(KnowledgeSheet.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(roadmapRepository.save(any(KnowledgeRoadmap.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ------------------------------------------------------------ fiches

    @Test
    void approveSheetPublishesRecordsReviewTracesAuditAndNotifiesAuthor() {
        KnowledgeSheet sheet = sheet(ContentStatus.REVIEW);
        sheet.setRejectionReason("ancien motif");
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        SheetResponse response = service.approveSheet(admin, sheet.getId());

        assertThat(response.getStatus()).isEqualTo(ContentStatus.PUBLISHED);
        assertThat(sheet.getPublishedAt()).isNotNull();
        assertThat(sheet.getReviewedAt()).isNotNull();
        assertThat(sheet.getReviewedBy()).isEqualTo(admin.getId());
        assertThat(sheet.getRejectionReason()).isNull();
        verify(auditLogService).record(eq(admin), eq("KNOWLEDGE_SHEET_APPROVED"), eq("KNOWLEDGE_SHEET"),
                eq(sheet.getId()), eq("Le glacis"));
        verify(notificationService).createNotification(eq(author.getId()), contains("Le glacis"));
    }

    @Test
    void rejectSheetKeepsTrimmedReasonAndTellsTheAuthorWhy() {
        KnowledgeSheet sheet = sheet(ContentStatus.REVIEW);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        SheetResponse response = service.rejectSheet(admin, sheet.getId(), "  Sources manquantes  ");

        assertThat(response.getStatus()).isEqualTo(ContentStatus.REJECTED);
        assertThat(sheet.getRejectionReason()).isEqualTo("Sources manquantes");
        assertThat(sheet.getPublishedAt()).isNull();
        verify(notificationService).createNotification(eq(author.getId()), contains("Sources manquantes"));
    }

    @Test
    void rejectWithoutReasonIsAllowed() {
        KnowledgeSheet sheet = sheet(ContentStatus.REVIEW);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        service.rejectSheet(admin, sheet.getId(), "   ");

        assertThat(sheet.getStatus()).isEqualTo(ContentStatus.REJECTED);
        assertThat(sheet.getRejectionReason()).isNull();
    }

    @Test
    void onlySheetsInReviewCanBeModerated() {
        KnowledgeSheet draft = sheet(ContentStatus.DRAFT);
        when(sheetRepository.findById(draft.getId())).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> service.approveSheet(admin, draft.getId()))
                .isInstanceOf(KnowledgeWorkflowException.class);
        assertThatThrownBy(() -> service.rejectSheet(admin, draft.getId(), "x"))
                .isInstanceOf(KnowledgeWorkflowException.class);
        verify(sheetRepository, never()).save(any());
        verify(auditLogService, never()).record(any(), anyString(), anyString(), any(), any());
    }

    @Test
    void unknownSheetIsReportedAsNotFound() {
        UUID id = UUID.randomUUID();
        when(sheetRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.approveSheet(admin, id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("introuvable");
    }

    @Test
    void notificationFailureNeverCancelsTheDecision() {
        KnowledgeSheet sheet = sheet(ContentStatus.REVIEW);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));
        doThrow(new RuntimeException("kernel down")).when(notificationService).createNotification(any(), anyString());

        SheetResponse response = service.approveSheet(admin, sheet.getId());

        assertThat(response.getStatus()).isEqualTo(ContentStatus.PUBLISHED);
    }

    @Test
    void deleteSheetRemovesItTracesAuditAndNotifiesAuthor() {
        KnowledgeSheet sheet = sheet(ContentStatus.PUBLISHED);
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        service.deleteSheet(admin, sheet.getId());

        verify(sheetRepository).delete(sheet);
        verify(auditLogService).record(eq(admin), eq("KNOWLEDGE_SHEET_DELETED"), eq("KNOWLEDGE_SHEET"),
                eq(sheet.getId()), eq("Le glacis"));
        verify(notificationService).createNotification(eq(author.getId()), contains("supprimée"));
    }

    // ------------------------------------------------------------ roadmaps

    @Test
    void approveRoadmapPublishesWhenAllCitedSheetsArePublished() {
        KnowledgeRoadmap roadmap = roadmap(ContentStatus.REVIEW, sheet(ContentStatus.PUBLISHED));
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        RoadmapResponse response = service.approveRoadmap(admin, roadmap.getId());

        assertThat(response.getStatus()).isEqualTo(ContentStatus.PUBLISHED);
        assertThat(roadmap.getPublishedAt()).isNotNull();
        assertThat(roadmap.getReviewedBy()).isEqualTo(admin.getId());
        verify(auditLogService).record(eq(admin), eq("KNOWLEDGE_ROADMAP_APPROVED"), eq("KNOWLEDGE_ROADMAP"),
                eq(roadmap.getId()), any());
        verify(notificationService).createNotification(eq(author.getId()), contains("Parcours huile"));
    }

    @Test
    void approveRoadmapIsRefusedWhenACitedSheetWasArchivedSinceSubmission() {
        KnowledgeRoadmap roadmap = roadmap(ContentStatus.REVIEW, sheet(ContentStatus.ARCHIVED));
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        assertThatThrownBy(() -> service.approveRoadmap(admin, roadmap.getId()))
                .isInstanceOf(KnowledgeWorkflowException.class)
                .hasMessageContaining("Le glacis");
        assertThat(roadmap.getStatus()).isEqualTo(ContentStatus.REVIEW);
        verify(roadmapRepository, never()).save(any());
    }

    @Test
    void rejectRoadmapStoresReason() {
        KnowledgeRoadmap roadmap = roadmap(ContentStatus.REVIEW, sheet(ContentStatus.PUBLISHED));
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));

        RoadmapResponse response = service.rejectRoadmap(admin, roadmap.getId(), "Étapes confuses");

        assertThat(response.getStatus()).isEqualTo(ContentStatus.REJECTED);
        assertThat(roadmap.getRejectionReason()).isEqualTo("Étapes confuses");
    }

    // ------------------------------------------------------------ lot

    @Test
    void batchApproveProcessesValidEntriesAndReportsTheOthers() {
        KnowledgeSheet ok = sheet(ContentStatus.REVIEW);
        KnowledgeSheet alreadyPublished = sheet(ContentStatus.PUBLISHED);
        UUID missing = UUID.randomUUID();
        when(sheetRepository.findById(ok.getId())).thenReturn(Optional.of(ok));
        when(sheetRepository.findById(alreadyPublished.getId())).thenReturn(Optional.of(alreadyPublished));
        when(sheetRepository.findById(missing)).thenReturn(Optional.empty());

        BatchModerationRequest request = new BatchModerationRequest();
        request.setType(BatchModerationRequest.ContentType.SHEET);
        request.setAction(BatchModerationRequest.Action.APPROVE);
        request.setIds(List.of(ok.getId(), alreadyPublished.getId(), missing, ok.getId()));

        BatchModerationResponse response = service.moderateBatch(admin, request);

        assertThat(response.getProcessed()).containsExactly(ok.getId());
        assertThat(response.getFailed()).extracting(BatchModerationResponse.Failure::getId)
                .containsExactly(alreadyPublished.getId(), missing);
        assertThat(ok.getStatus()).isEqualTo(ContentStatus.PUBLISHED);
        assertThat(alreadyPublished.getStatus()).isEqualTo(ContentStatus.PUBLISHED);
    }

    @Test
    void batchRejectAppliesTheSameReasonToEveryRoadmap() {
        KnowledgeRoadmap first = roadmap(ContentStatus.REVIEW, sheet(ContentStatus.PUBLISHED));
        KnowledgeRoadmap second = roadmap(ContentStatus.REVIEW, sheet(ContentStatus.PUBLISHED));
        when(roadmapRepository.findById(first.getId())).thenReturn(Optional.of(first));
        when(roadmapRepository.findById(second.getId())).thenReturn(Optional.of(second));

        BatchModerationRequest request = new BatchModerationRequest();
        request.setType(BatchModerationRequest.ContentType.ROADMAP);
        request.setAction(BatchModerationRequest.Action.REJECT);
        request.setIds(List.of(first.getId(), second.getId()));
        request.setReason("Hors sujet");

        BatchModerationResponse response = service.moderateBatch(admin, request);

        assertThat(response.getProcessed()).containsExactly(first.getId(), second.getId());
        assertThat(response.getFailed()).isEmpty();
        assertThat(first.getRejectionReason()).isEqualTo("Hors sujet");
        assertThat(second.getRejectionReason()).isEqualTo("Hors sujet");
    }

    // ------------------------------------------------------------ file d'attente

    @Test
    void queueListsOnlyContentInReviewOldestSubmissionFirst() {
        KnowledgeSheet recent = sheet(ContentStatus.REVIEW);
        recent.setSubmittedAt(LocalDateTime.now());
        KnowledgeSheet old = sheet(ContentStatus.REVIEW);
        old.setSubmittedAt(LocalDateTime.now().minusDays(3));
        when(sheetRepository.findByStatus(ContentStatus.REVIEW)).thenReturn(List.of(recent, old));
        KnowledgeRoadmap roadmap = roadmap(ContentStatus.REVIEW, sheet(ContentStatus.PUBLISHED));
        when(roadmapRepository.findByStatus(ContentStatus.REVIEW)).thenReturn(List.of(roadmap));

        ModerationQueueResponse queue = service.getQueue();

        assertThat(queue.getSheets()).extracting(SheetResponse::getId).containsExactly(old.getId(), recent.getId());
        assertThat(queue.getRoadmaps()).extracting(RoadmapResponse::getId).containsExactly(roadmap.getId());
    }

    @Test
    void listWithoutStatusCoversEveryStatus() {
        KnowledgeSheet draft = sheet(ContentStatus.DRAFT);
        when(sheetRepository.findByStatus(any())).thenReturn(List.of());
        when(sheetRepository.findByStatus(ContentStatus.DRAFT)).thenReturn(List.of(draft));

        assertThat(service.listSheets(null)).extracting(SheetResponse::getId).containsExactly(draft.getId());
        verify(sheetRepository, org.mockito.Mockito.times(ContentStatus.values().length)).findByStatus(any());
    }

    // ------------------------------------------------------------ helpers

    private KnowledgeSheet sheet(ContentStatus status) {
        return KnowledgeSheet.builder()
                .id(UUID.randomUUID())
                .slug("le-glacis-" + UUID.randomUUID())
                .title("Le glacis")
                .question("Qu'est-ce que le glacis ?")
                .level(KnowledgeLevel.BEGINNER)
                .category(category)
                .authorId(author.getId())
                .status(status)
                .build();
    }

    private KnowledgeRoadmap roadmap(ContentStatus status, KnowledgeSheet... sheets) {
        KnowledgeRoadmap roadmap = KnowledgeRoadmap.builder()
                .id(UUID.randomUUID())
                .slug("parcours-" + UUID.randomUUID())
                .title("Parcours huile")
                .level(KnowledgeLevel.BEGINNER)
                .category(category)
                .authorId(author.getId())
                .status(status)
                .build();
        roadmap.replaceSteps(new ArrayList<>(List.of(KnowledgeRoadmapStep.builder()
                .title("Étape 1")
                .sheets(new ArrayList<>(List.of(sheets)))
                .build())));
        return roadmap;
    }
}
