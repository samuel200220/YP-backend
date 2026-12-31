package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.knowledge.application.service.KnowledgeReportService;
import com.yowpainter.modules.knowledge.domain.model.ReportStatus;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ReportRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ReportResolutionRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.ReportResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Knowledge - Signalements", description = "Signalement de contenus ou de comptes et traitement par l'administrateur")
public class KnowledgeReportController {

    private final KnowledgeReportService reportService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @PostMapping("/public/knowledge/reports")
    @Operation(summary = "Signaler une fiche, une roadmap ou un artiste (visiteur anonyme)")
    public ResponseEntity<ReportResponse> submit(@Valid @RequestBody ReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportService.submit(request));
    }

    @GetMapping("/admin/knowledge/reports")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lister les signalements (filtre optionnel OPEN / RESOLVED / DISMISSED)")
    public ResponseEntity<PageResponse<ReportResponse>> list(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(reportService.list(status, page, size));
    }

    @PostMapping("/admin/knowledge/reports/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Marquer un signalement comme traite")
    public ResponseEntity<ReportResponse> resolve(Authentication authentication, @PathVariable UUID id,
                                                  @Valid @RequestBody(required = false) ReportResolutionRequest request) {
        return ResponseEntity.ok(reportService.resolve(
                authenticatedUserResolver.requireUser(authentication), id, note(request)));
    }

    @PostMapping("/admin/knowledge/reports/{id}/dismiss")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ignorer un signalement infonde")
    public ResponseEntity<ReportResponse> dismiss(Authentication authentication, @PathVariable UUID id,
                                                  @Valid @RequestBody(required = false) ReportResolutionRequest request) {
        return ResponseEntity.ok(reportService.dismiss(
                authenticatedUserResolver.requireUser(authentication), id, note(request)));
    }

    private static String note(ReportResolutionRequest request) {
        return request == null ? null : request.getNote();
    }
}
