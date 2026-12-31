package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeReport;
import com.yowpainter.modules.knowledge.domain.model.ReportStatus;
import com.yowpainter.modules.knowledge.domain.model.ReportTargetType;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeReportRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ReportRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ReportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.MAX_PAGE_SIZE;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.trimToNull;

/**
 * Signalements de contenus ou de comptes par les visiteurs, traites par l'administrateur.
 */
@Service
@RequiredArgsConstructor
public class KnowledgeReportService {

    private static final String AUDIT_TARGET = "KNOWLEDGE_REPORT";

    private final KnowledgeReportRepositoryPort reportRepository;
    private final KnowledgeSheetRepositoryPort sheetRepository;
    private final KnowledgeRoadmapRepositoryPort roadmapRepository;
    private final ArtistRepositoryPort artistRepository;
    private final AuditLogService auditLogService;

    /** Public : la cible doit exister (une fiche doit etre publiee pour etre signalee). */
    @Transactional
    public ReportResponse submit(ReportRequest request) {
        KnowledgeReport report = KnowledgeReport.builder()
                .targetType(request.getTargetType())
                .targetId(request.getTargetId())
                .targetLabel(resolveTargetLabel(request.getTargetType(), request.getTargetId()))
                .reason(request.getReason().trim())
                .reporterName(trimToNull(request.getReporterName()))
                .status(ReportStatus.OPEN)
                .build();
        return toResponse(reportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> list(ReportStatus status, int page, int size) {
        return PageResponse.of(
                reportRepository.search(status, PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE))),
                this::toResponse);
    }

    /** Signalement traite : l'administrateur a pris une mesure (suppression, suspension...). */
    @Transactional
    public ReportResponse resolve(AppUser admin, UUID id, String note) {
        return close(admin, id, note, ReportStatus.RESOLVED, "KNOWLEDGE_REPORT_RESOLVED");
    }

    /** Signalement ignore : infonde ou sans suite. */
    @Transactional
    public ReportResponse dismiss(AppUser admin, UUID id, String note) {
        return close(admin, id, note, ReportStatus.DISMISSED, "KNOWLEDGE_REPORT_DISMISSED");
    }

    private ReportResponse close(AppUser admin, UUID id, String note, ReportStatus target, String auditAction) {
        KnowledgeReport report = reportRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Signalement introuvable : " + id));
        if (report.getStatus() != ReportStatus.OPEN) {
            throw new KnowledgeWorkflowException("Ce signalement est deja clos (" + report.getStatus() + ")");
        }
        report.setStatus(target);
        report.setResolutionNote(trimToNull(note));
        report.setHandledBy(admin.getId());
        report.setHandledAt(LocalDateTime.now());
        KnowledgeReport saved = reportRepository.save(report);
        auditLogService.record(admin, auditAction, AUDIT_TARGET, id,
                saved.getTargetType() + " " + saved.getTargetLabel());
        return toResponse(saved);
    }

    private String resolveTargetLabel(ReportTargetType type, UUID id) {
        return switch (type) {
            case SHEET -> sheetRepository.findById(id)
                    .filter(sheet -> sheet.isPublished())
                    .map(sheet -> sheet.getTitle())
                    .orElseThrow(() -> new IllegalArgumentException("Fiche introuvable : " + id));
            case ROADMAP -> roadmapRepository.findById(id)
                    .filter(roadmap -> roadmap.isPublished())
                    .map(roadmap -> roadmap.getTitle())
                    .orElseThrow(() -> new IllegalArgumentException("Roadmap introuvable : " + id));
            case ARTIST -> artistRepository.findById(id)
                    .map(Artist::getArtistName)
                    .orElseThrow(() -> new IllegalArgumentException("Artiste introuvable : " + id));
        };
    }

    private ReportResponse toResponse(KnowledgeReport report) {
        return ReportResponse.builder()
                .id(report.getId())
                .targetType(report.getTargetType())
                .targetId(report.getTargetId())
                .targetLabel(report.getTargetLabel())
                .reason(report.getReason())
                .reporterName(report.getReporterName())
                .status(report.getStatus())
                .resolutionNote(report.getResolutionNote())
                .handledBy(report.getHandledBy())
                .handledAt(report.getHandledAt())
                .createdAt(report.getCreatedAt())
                .build();
    }
}
