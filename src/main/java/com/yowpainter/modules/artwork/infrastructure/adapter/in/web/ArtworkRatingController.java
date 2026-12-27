package com.yowpainter.modules.artwork.infrastructure.adapter.in.web;

import com.yowpainter.modules.artwork.application.service.ArtworkRatingService;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkCommentReplyRequest;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkCommentReplyResponse;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkLikeRequest;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkRateRequest;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkRatingCommentRequest;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkRatingCommentResponse;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkReactionResponse;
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

/**
 * Réactions (like/dislike, note) et commentaires par œuvre, adossés au module d'évaluations
 * du kernel ({@code /api/v1/ratings}). Réservé aux utilisateurs connectés (acheteur ou artiste).
 * Le frontend ne parle jamais au kernel : tout transite par ce contrôleur.
 */
@RestController
@RequestMapping("/api/artworks")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Artwork Ratings", description = "Liker, noter et commenter une œuvre (via le module ratings du kernel)")
public class ArtworkRatingController {

    private final ArtworkRatingService artworkRatingService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    // ── Likes / dislikes / note ──
    @PostMapping("/{artworkId}/like")
    @Operation(summary = "Liker (isLike=true) ou disliker (isLike=false) une œuvre")
    public ResponseEntity<Void> like(@PathVariable UUID artworkId,
                                     @RequestBody ArtworkLikeRequest request,
                                     Authentication authentication) {
        artworkRatingService.like(authenticatedUserResolver.requireUser(authentication), artworkId, request.isLike());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{artworkId}/rate")
    @Operation(summary = "Noter une œuvre (score 0..5 + retour optionnel)")
    public ResponseEntity<Void> rate(@PathVariable UUID artworkId,
                                     @Valid @RequestBody ArtworkRateRequest request,
                                     Authentication authentication) {
        artworkRatingService.rate(authenticatedUserResolver.requireUser(authentication),
                artworkId, request.score(), request.feedback());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{artworkId}/reactions")
    @Operation(summary = "Compteurs de likes/dislikes + position de l'utilisateur courant")
    public ResponseEntity<ArtworkReactionResponse> reactions(@PathVariable UUID artworkId,
                                                             Authentication authentication) {
        return ResponseEntity.ok(artworkRatingService.getReactions(
                authenticatedUserResolver.requireUser(authentication), artworkId));
    }

    // ── Commentaires ──
    @PostMapping("/{artworkId}/comments")
    @Operation(summary = "Commenter une œuvre")
    public ResponseEntity<ArtworkRatingCommentResponse> addComment(@PathVariable UUID artworkId,
                                                                   @Valid @RequestBody ArtworkRatingCommentRequest request,
                                                                   Authentication authentication) {
        ArtworkRatingCommentResponse created = artworkRatingService.addComment(
                authenticatedUserResolver.requireUser(authentication), artworkId, request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{artworkId}/comments")
    @Operation(summary = "Lister les commentaires d'une œuvre")
    public ResponseEntity<List<ArtworkRatingCommentResponse>> comments(@PathVariable UUID artworkId) {
        return ResponseEntity.ok(artworkRatingService.getComments(artworkId));
    }

    @DeleteMapping("/comments/{commentId}")
    @Operation(summary = "Supprimer un commentaire")
    public ResponseEntity<Void> deleteComment(@PathVariable UUID commentId) {
        artworkRatingService.deleteComment(commentId);
        return ResponseEntity.noContent().build();
    }

    // ── Réponses aux commentaires ──
    @PostMapping("/comments/{commentId}/replies")
    @Operation(summary = "Répondre à un commentaire")
    public ResponseEntity<ArtworkCommentReplyResponse> reply(@PathVariable UUID commentId,
                                                             @Valid @RequestBody ArtworkCommentReplyRequest request,
                                                             Authentication authentication) {
        ArtworkCommentReplyResponse created = artworkRatingService.replyToComment(
                authenticatedUserResolver.requireUser(authentication), commentId, request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/comments/{commentId}/replies")
    @Operation(summary = "Lister les réponses d'un commentaire")
    public ResponseEntity<List<ArtworkCommentReplyResponse>> replies(@PathVariable UUID commentId) {
        return ResponseEntity.ok(artworkRatingService.getReplies(commentId));
    }

    @DeleteMapping("/comment-replies/{replyId}")
    @Operation(summary = "Supprimer une réponse")
    public ResponseEntity<Void> deleteReply(@PathVariable UUID replyId) {
        artworkRatingService.deleteReply(replyId);
        return ResponseEntity.noContent().build();
    }
}
