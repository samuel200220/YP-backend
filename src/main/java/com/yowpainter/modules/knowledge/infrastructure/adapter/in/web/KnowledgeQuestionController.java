package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.knowledge.application.service.KnowledgeQuestionService;
import com.yowpainter.modules.knowledge.domain.model.QuestionStatus;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.QuestionLinkRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.QuestionRequest;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.QuestionResponse;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Knowledge - Questions", description = "Questions des visiteurs et reponses des artistes")
public class KnowledgeQuestionController {

    private final KnowledgeQuestionService questionService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @PostMapping("/public/knowledge/questions")
    @Operation(summary = "Poser une question (visiteur anonyme)")
    public ResponseEntity<QuestionResponse> ask(@Valid @RequestBody QuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(questionService.ask(request));
    }

    @GetMapping("/public/knowledge/questions")
    @Operation(summary = "Questions recentes des visiteurs (reponse visible seulement si le contenu lie est publie)")
    public ResponseEntity<List<QuestionResponse>> listPublic(@RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(questionService.listPublic(limit));
    }

    @GetMapping("/knowledge/questions")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Lister les questions des visiteurs (filtre optionnel PENDING / ANSWERED)")
    public ResponseEntity<List<QuestionResponse>> list(@RequestParam(required = false) QuestionStatus status) {
        return ResponseEntity.ok(questionService.list(status));
    }

    @PostMapping("/knowledge/questions/{id}/link")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Repondre a une question par un texte, ou avec une de mes fiches ou roadmaps")
    public ResponseEntity<QuestionResponse> link(Authentication authentication, @PathVariable UUID id,
                                                 @Valid @RequestBody QuestionLinkRequest request) {
        Artist artist = authenticatedUserResolver.requireArtist(authentication);
        return ResponseEntity.ok(questionService.link(artist, id, request));
    }

    @DeleteMapping("/admin/knowledge/questions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer une question abusive (Admin)")
    public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
        questionService.delete(authenticatedUserResolver.requireUser(authentication), id);
        return ResponseEntity.noContent().build();
    }
}
