package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeReport;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.ReportStatus;
import com.yowpainter.modules.knowledge.domain.model.ReportTargetType;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeReportRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ReportRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ReportResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeReportServiceTest {

    @Mock private KnowledgeReportRepositoryPort reportRepository;
    @Mock private KnowledgeSheetRepositoryPort sheetRepository;
    @Mock private KnowledgeRoadmapRepositoryPort roadmapRepository;
    @Mock private ArtistRepositoryPort artistRepository;
    @Mock private AuditLogService auditLogService;

    private KnowledgeReportService service;
    private AppUser admin;

    @BeforeEach
    void setUp() {
        service = new KnowledgeReportService(reportRepository, sheetRepository, roadmapRepository,
                artistRepository, auditLogService);
        admin = AppUser.builder().id(UUID.randomUUID()).email("admin@example.test").build();
        lenient().when(reportRepository.save(any(KnowledgeReport.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void visitorCanReportAPublishedSheetAndTheTitleIsSnapshotted() {
        KnowledgeSheet sheet = KnowledgeSheet.builder().id(UUID.randomUUID()).title("Glacis")
                .status(ContentStatus.PUBLISHED).build();
        when(sheetRepository.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        ReportResponse response = service.submit(request(ReportTargetType.SHEET, sheet.getId(), "  Contenu inexact "));

        assertThat(response.getStatus()).isEqualTo(ReportStatus.OPEN);
        assertThat(response.getTargetLabel()).isEqualTo("Glacis");
        assertThat(response.getReason()).isEqualTo("Contenu inexact");
    }

    @Test
    void visitorCanReportARoadmapAndAnArtist() {
        KnowledgeRoadmap roadmap = KnowledgeRoadmap.builder().id(UUID.randomUUID()).title("Parcours")
                .status(ContentStatus.PUBLISHED).build();
        Artist artist = new Artist();
        artist.setId(UUID.randomUUID());
        artist.setArtistName("Compte suspect");
        when(roadmapRepository.findById(roadmap.getId())).thenReturn(Optional.of(roadmap));
        when(artistRepository.findById(artist.getId())).thenReturn(Optional.of(artist));

        assertThat(service.submit(request(ReportTargetType.ROADMAP, roadmap.getId(), "Incomplete")).getTargetLabel())
                .isEqualTo("Parcours");
        assertThat(service.submit(request(ReportTargetType.ARTIST, artist.getId(), "Spam")).getTargetLabel())
                .isEqualTo("Compte suspect");
    }

    @Test
    void unpublishedOrUnknownTargetsCannotBeReported() {
        KnowledgeSheet draft = KnowledgeSheet.builder().id(UUID.randomUUID()).title("Brouillon")
                .status(ContentStatus.DRAFT).build();
        UUID unknownArtist = UUID.randomUUID();
        when(sheetRepository.findById(draft.getId())).thenReturn(Optional.of(draft));
        when(artistRepository.findById(unknownArtist)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submit(request(ReportTargetType.SHEET, draft.getId(), "x")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("introuvable");
        assertThatThrownBy(() -> service.submit(request(ReportTargetType.ARTIST, unknownArtist, "x")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("introuvable");
        verify(reportRepository, never()).save(any());
    }

    @Test
    void resolveClosesTheReportTracesAuditAndRecordsWhoHandledIt() {
        KnowledgeReport report = open();
        when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));

        ReportResponse response = service.resolve(admin, report.getId(), " Fiche corrigée ");

        assertThat(response.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(response.getResolutionNote()).isEqualTo("Fiche corrigée");
        assertThat(response.getHandledBy()).isEqualTo(admin.getId());
        assertThat(response.getHandledAt()).isNotNull();
        verify(auditLogService).record(admin, "KNOWLEDGE_REPORT_RESOLVED", "KNOWLEDGE_REPORT",
                report.getId(), "SHEET Glacis");
    }

    @Test
    void dismissMarksTheReportDismissed() {
        KnowledgeReport report = open();
        when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));

        assertThat(service.dismiss(admin, report.getId(), null).getStatus()).isEqualTo(ReportStatus.DISMISSED);
    }

    @Test
    void aClosedReportCannotBeClosedAgain() {
        KnowledgeReport report = open();
        report.setStatus(ReportStatus.DISMISSED);
        when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));

        assertThatThrownBy(() -> service.resolve(admin, report.getId(), null))
                .isInstanceOf(KnowledgeWorkflowException.class);
    }

    @Test
    void unknownReportIsReportedAsNotFound() {
        UUID id = UUID.randomUUID();
        when(reportRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.dismiss(admin, id, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("introuvable");
    }

    private ReportRequest request(ReportTargetType type, UUID id, String reason) {
        ReportRequest request = new ReportRequest();
        request.setTargetType(type);
        request.setTargetId(id);
        request.setReason(reason);
        return request;
    }

    private KnowledgeReport open() {
        return KnowledgeReport.builder().id(UUID.randomUUID()).targetType(ReportTargetType.SHEET)
                .targetId(UUID.randomUUID()).targetLabel("Glacis").reason("Inexact").build();
    }
}
