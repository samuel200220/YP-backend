package com.yowpainter.modules.feedback.infrastructure.adapter.in.web;

import com.yowpainter.modules.feedback.application.service.AppRatingService;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.AppCommentRequest;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.AppLikeRequest;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.AppRatingStatsResponse;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.AppTestimonialResponse;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.MyRatingResponse;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.RateApplicationRequest;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Notation et avis (témoignages) sur l'application YowPainter.
 * <p>
 * Écritures réservées aux utilisateurs connectés (acheteur ou artiste) ;
 * lectures publiques (affichées sur la page d'accueil sans connexion).
 * </p>
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "App Ratings", description = "Noter l'application YowPainter et laisser un avis/témoignage")
public class AppRatingController {

    private final AppRatingService appRatingService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    // ─────────────────────────  Écritures (authentifié)  ─────────────────────────

    @PostMapping("/ratings/rate")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Noter l'application (score 1..5 + retour optionnel)")
    public ResponseEntity<Void> rate(@Valid @RequestBody RateApplicationRequest request, Authentication authentication) {
        appRatingService.rateApplication(
                authenticatedUserResolver.requireUser(authentication), request.getScore(), request.getFeedback());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/ratings/like")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "J'aime / je n'aime pas l'application")
    public ResponseEntity<Void> like(@RequestBody AppLikeRequest request, Authentication authentication) {
        appRatingService.likeApplication(authenticatedUserResolver.requireUser(authentication), request.isLike());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/ratings/testimonials")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Laisser un avis/témoignage sur l'application")
    public ResponseEntity<Void> addTestimonial(@Valid @RequestBody AppCommentRequest request, Authentication authentication) {
        appRatingService.addTestimonial(authenticatedUserResolver.requireUser(authentication), request.getContent());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/ratings/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Ma position sur l'application (liké / disliké)")
    public ResponseEntity<MyRatingResponse> myRating(Authentication authentication) {
        return ResponseEntity.ok(appRatingService.getMyRating(authenticatedUserResolver.requireUser(authentication)));
    }

    // ─────────────────────────  Lectures (publiques)  ─────────────────────────

    @GetMapping("/public/ratings/testimonials")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Lister les avis/témoignages sur l'application")
    public ResponseEntity<List<AppTestimonialResponse>> testimonials() {
        return ResponseEntity.ok(appRatingService.getTestimonials());
    }

    @GetMapping("/public/ratings/stats")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Statistiques d'appréciation de l'application")
    public ResponseEntity<AppRatingStatsResponse> stats() {
        return ResponseEntity.ok(appRatingService.getStats());
    }
}
