package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.domain.exception.KnowledgeWorkflowException;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeRoadmapRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.AuthorSummary;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.BatchModerationRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.BatchModerationResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ModerationQueueResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.RoadmapResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;
import com.yowpainter.modules.notification.application.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.requireStatus;
import static com.yowpainter.modules.knowledge.application.service.KnowledgeWorkflowRules.trimToNull;

/**
 * Moderation des fiches et roadmaps par l'administrateur : file d'attente, approbation,
 * rejet (unitaire ou en lot) et suppression. Chaque decision est tracee dans le journal
 * d'audit et notifiee a l'auteur.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KnowledgeModerationService {

    private static final String SHEET = "KNOWLEDGE_SHEET";
    private static final String ROADMAP = "KNOWLEDGE_ROADMAP";
    private static final String SHEET_LABEL = "Une fiche";
    private static final String ROADMAP_LABEL = "Une roadmap";

    private final KnowledgeSheetRepositoryPort sheetRepository;
    private final KnowledgeRoadmapRepositoryPort roadmapRepository;
    private final KnowledgeSheetService sheetService;
    private final KnowledgeRoadmapService roadmapService;
    private final KnowledgeSheetMapper sheetMapper;
    private final KnowledgeAuthorResolver authorResolver;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    // =====================================================================
    // Consultation
    // =====================================================================

    /** Contenus en attente de moderation, les plus anciennes soumissions en premier. */
    @Transactional(readOnly = true)
    public ModerationQueueResponse getQueue() {
        return ModerationQueueResponse.builder()
                .sheets(listSheets(ContentStatus.REVIEW))
                .roadmaps(listRoadmaps(ContentStatus.REVIEW))
                .build();
    }

    /** @param status null = tous les statuts */
    @Transactional(readOnly = true)
    public List<SheetResponse> listSheets(ContentStatus status) {
        Map<UUID, AuthorSummary> cache = authorResolver.newCache();
        return statuses(status).stream()
                .flatMap(s -> sheetRepository.findByStatus(s).stream())
                .sorted(Comparator.comparing(KnowledgeSheet::getSubmittedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(sheet -> sheetMapper.toSummary(sheet, cache))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoadmapResponse> listRoadmaps(ContentStatus status) {
        Map<UUID, AuthorSummary> cache = authorResolver.newCache();
        return statuses(status).stream()
                .flatMap(s -> roadmapRepository.findByStatus(s).stream())
                .sorted(Comparator.comparing(KnowledgeRoadmap::getSubmittedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(roadmap -> roadmapService.toSummary(roadmap, cache, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public SheetResponse getSheet(UUID id) {
        return sheetService.toFullDetail(sheetService.requireSheet(id), false);
    }

    @Transactional(readOnly = true)
    public RoadmapResponse getRoadmap(UUID id) {
        return roadmapService.toDetail(roadmapService.requireRoadmap(id), false);
    }

    // =====================================================================
    // Decisions unitaires
    // =====================================================================

    @Transactional
    public SheetResponse approveSheet(AppUser admin, UUID id) {
        return sheetService.toFullDetail(doApproveSheet(admin, id), false);
    }

    @Transactional
    public SheetResponse rejectSheet(AppUser admin, UUID id, String reason) {
        return sheetService.toFullDetail(doRejectSheet(admin, id, reason), false);
    }

    @Transactional
    public RoadmapResponse approveRoadmap(AppUser admin, UUID id) {
        return roadmapService.toDetail(doApproveRoadmap(admin, id), false);
    }

    @Transactional
    public RoadmapResponse rejectRoadmap(AppUser admin, UUID id, String reason) {
        return roadmapService.toDetail(doRejectRoadmap(admin, id, reason), false);
    }

    // =====================================================================
    // Traitement en lot
    // =====================================================================

    /**
     * Traite chaque identifiant independamment : un contenu invalide n'empeche pas
     * les autres d'etre traites, il est signale dans {@code failed}.
     */
    @Transactional
    public BatchModerationResponse moderateBatch(AppUser admin, BatchModerationRequest request) {
        List<UUID> processed = new ArrayList<>();
        List<BatchModerationResponse.Failure> failed = new ArrayList<>();
        for (UUID id : new java.util.LinkedHashSet<>(request.getIds())) {
            try {
                boolean sheet = request.getType() == BatchModerationRequest.ContentType.SHEET;
                if (request.getAction() == BatchModerationRequest.Action.APPROVE) {
                    if (sheet) {
                        doApproveSheet(admin, id);
                    } else {
                        doApproveRoadmap(admin, id);
                    }
                } else if (sheet) {
                    doRejectSheet(admin, id, request.getReason());
                } else {
                    doRejectRoadmap(admin, id, request.getReason());
                }
                processed.add(id);
            } catch (IllegalArgumentException | KnowledgeWorkflowException ex) {
                failed.add(BatchModerationResponse.Failure.builder().id(id).message(ex.getMessage()).build());
            }
        }
        return BatchModerationResponse.builder().processed(processed).failed(failed).build();
    }

    // =====================================================================
    // Suppression (contenu non conforme)
    // =====================================================================

    @Transactional
    public void deleteSheet(AppUser admin, UUID id) {
        KnowledgeSheet sheet = sheetService.requireSheet(id);
        UUID authorId = sheet.getAuthorId();
        String title = sheet.getTitle();
        sheetRepository.delete(sheet);
        auditLogService.record(admin, "KNOWLEDGE_SHEET_DELETED", SHEET, id, title);
        notifyAuthor(authorId, "Votre fiche « " + title + " » a été supprimée par la modération.");
    }

    @Transactional
    public void deleteRoadmap(AppUser admin, UUID id) {
        KnowledgeRoadmap roadmap = roadmapService.requireRoadmap(id);
        UUID authorId = roadmap.getAuthorId();
        String title = roadmap.getTitle();
        roadmapRepository.delete(roadmap);
        auditLogService.record(admin, "KNOWLEDGE_ROADMAP_DELETED", ROADMAP, id, title);
        notifyAuthor(authorId, "Votre roadmap « " + title + " » a été supprimée par la modération.");
    }

    // =====================================================================
    // Interne
    // =====================================================================

    private KnowledgeSheet doApproveSheet(AppUser admin, UUID id) {
        KnowledgeSheet sheet = sheetService.requireSheet(id);
        requireStatus(sheet.getStatus(), SHEET_LABEL, "approuvee", ContentStatus.REVIEW);
        LocalDateTime now = LocalDateTime.now();
        sheet.setStatus(ContentStatus.PUBLISHED);
        sheet.setPublishedAt(now);
        sheet.setReviewedAt(now);
        sheet.setReviewedBy(admin.getId());
        sheet.setRejectionReason(null);
        KnowledgeSheet saved = sheetRepository.save(sheet);
        auditLogService.record(admin, "KNOWLEDGE_SHEET_APPROVED", SHEET, id, saved.getTitle());
        notifyAuthor(saved.getAuthorId(), "Votre fiche « " + saved.getTitle() + " » a été publiée.");
        return saved;
    }

    private KnowledgeSheet doRejectSheet(AppUser admin, UUID id, String reason) {
        KnowledgeSheet sheet = sheetService.requireSheet(id);
        requireStatus(sheet.getStatus(), SHEET_LABEL, "rejetee", ContentStatus.REVIEW);
        String cleanReason = trimToNull(reason);
        sheet.setStatus(ContentStatus.REJECTED);
        sheet.setReviewedAt(LocalDateTime.now());
        sheet.setReviewedBy(admin.getId());
        sheet.setRejectionReason(cleanReason);
        KnowledgeSheet saved = sheetRepository.save(sheet);
        auditLogService.record(admin, "KNOWLEDGE_SHEET_REJECTED", SHEET, id, details(saved.getTitle(), cleanReason));
        notifyAuthor(saved.getAuthorId(), "Votre fiche « " + saved.getTitle() + " » a été rejetée"
                + (cleanReason != null ? " : " + cleanReason : "."));
        return saved;
    }

    private KnowledgeRoadmap doApproveRoadmap(AppUser admin, UUID id) {
        KnowledgeRoadmap roadmap = roadmapService.requireRoadmap(id);
        requireStatus(roadmap.getStatus(), ROADMAP_LABEL, "approuvee", ContentStatus.REVIEW);
        // Une fiche citee a pu etre archivee ou supprimee depuis la soumission.
        List<String> unpublished = roadmap.getSteps().stream()
                .flatMap(step -> step.getSheets().stream())
                .filter(sheet -> !sheet.isPublished())
                .map(KnowledgeSheet::getTitle)
                .distinct()
                .toList();
        if (!unpublished.isEmpty()) {
            throw new KnowledgeWorkflowException("La roadmap cite des fiches non publiees : "
                    + String.join(", ", unpublished));
        }
        LocalDateTime now = LocalDateTime.now();
        roadmap.setStatus(ContentStatus.PUBLISHED);
        roadmap.setPublishedAt(now);
        roadmap.setReviewedAt(now);
        roadmap.setReviewedBy(admin.getId());
        roadmap.setRejectionReason(null);
        KnowledgeRoadmap saved = roadmapRepository.save(roadmap);
        auditLogService.record(admin, "KNOWLEDGE_ROADMAP_APPROVED", ROADMAP, id, saved.getTitle());
        notifyAuthor(saved.getAuthorId(), "Votre roadmap « " + saved.getTitle() + " » a été publiée.");
        return saved;
    }

    private KnowledgeRoadmap doRejectRoadmap(AppUser admin, UUID id, String reason) {
        KnowledgeRoadmap roadmap = roadmapService.requireRoadmap(id);
        requireStatus(roadmap.getStatus(), ROADMAP_LABEL, "rejetee", ContentStatus.REVIEW);
        String cleanReason = trimToNull(reason);
        roadmap.setStatus(ContentStatus.REJECTED);
        roadmap.setReviewedAt(LocalDateTime.now());
        roadmap.setReviewedBy(admin.getId());
        roadmap.setRejectionReason(cleanReason);
        KnowledgeRoadmap saved = roadmapRepository.save(roadmap);
        auditLogService.record(admin, "KNOWLEDGE_ROADMAP_REJECTED", ROADMAP, id, details(saved.getTitle(), cleanReason));
        notifyAuthor(saved.getAuthorId(), "Votre roadmap « " + saved.getTitle() + " » a été rejetée"
                + (cleanReason != null ? " : " + cleanReason : "."));
        return saved;
    }

    /** Une notification en echec ne doit jamais annuler une decision de moderation. */
    private void notifyAuthor(UUID authorId, String message) {
        try {
            notificationService.createNotification(authorId, message);
        } catch (Exception ex) {
            log.warn("Notification de moderation non envoyee a {}: {}", authorId, ex.getMessage());
        }
    }

    private static String details(String title, String reason) {
        return reason == null ? title : title + " — " + reason;
    }

    private static List<ContentStatus> statuses(ContentStatus status) {
        return status == null ? List.of(ContentStatus.values()) : List.of(status);
    }
}
