package com.yowpainter.modules.admin.infrastructure.adapter.in.web;

import com.yowpainter.modules.search.application.service.YowYobSearchSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/search")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Search", description = "Reindexation des donnees YowPainter vers YowYob Search")
public class AdminSearchController {

    private final YowYobSearchSyncService searchSyncService;

    @PostMapping("/reindex")
    @Operation(summary = "Reindexer en masse les artistes actifs, oeuvres publiees et evenements vers YowYob Search (_bulk)")
    public ResponseEntity<Map<String, Integer>> reindexAll() {
        return ResponseEntity.ok(searchSyncService.reindexAll());
    }
}
