package com.yowpainter.modules.feedback.application.service;

import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.AppRatingStatsResponse;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.AppTestimonialResponse;
import com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto.MyRatingResponse;
import com.yowpainter.shared.kernel.port.KernelRatingPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Notation et avis (témoignages) portant sur <strong>l'application YowPainter</strong>.
 * <p>
 * Délègue au module d'évaluations du kernel ({@code /api/v1/ratings}) : toutes
 * les opérations sont keyées sur l'identifiant d'application fixe
 * {@link #applicationId} avec {@code entityType = APPLICATION}.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppRatingService {

    private final KernelRatingPort kernelRatingPort;

    /** Identifiant de l'« entité application » YowPainter côté kernel. */
    @Value("${app.rating.application-id:7e5c9a10-0000-4000-8000-000000000001}")
    private UUID applicationId;

    /** Note l'application : score (1..5) + retour optionnel. */
    public void rateApplication(AppUser user, int score, String feedback) {
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("La note doit être comprise entre 1 et 5");
        }
        UUID kernelUserId = requireKernelUserId(user);
        kernelRatingPort.rate(kernelUserId, applicationId, KernelRatingPort.ENTITY_APPLICATION, score, feedback);
    }

    /** « J'aime » / « je n'aime pas » l'application. */
    public void likeApplication(AppUser user, boolean isLike) {
        kernelRatingPort.likeOrDislike(requireKernelUserId(user), applicationId,
                KernelRatingPort.ENTITY_APPLICATION, isLike);
    }

    /** Ajoute un avis/témoignage sur l'application. */
    public void addTestimonial(AppUser user, String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Le contenu de l'avis est requis");
        }
        kernelRatingPort.createComment(content.trim(), requireKernelUserId(user), displayName(user),
                applicationId, KernelRatingPort.ENTITY_APPLICATION);
    }

    /** Liste les avis/témoignages, du plus récent au plus ancien. */
    public List<AppTestimonialResponse> getTestimonials() {
        return kernelRatingPort.getComments(applicationId).stream()
                .sorted(Comparator.comparing(
                        com.yowpainter.shared.kernel.adapter.dto.KernelCommentResponseDto::createdAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(c -> AppTestimonialResponse.builder()
                        .id(c.id())
                        .authorName(c.commentByName())
                        .content(c.content())
                        .createdAt(c.createdAt())
                        .build())
                .collect(Collectors.toList());
    }

    /** Statistiques publiques (totaux de likes/dislikes). */
    public AppRatingStatsResponse getStats() {
        return AppRatingStatsResponse.builder()
                .totalLikes(kernelRatingPort.getTotalLikes(applicationId))
                .totalDislikes(kernelRatingPort.getTotalDislikes(applicationId))
                .build();
    }

    /** Position de l'utilisateur courant (a-t-il liké / disliké l'application ?). */
    public MyRatingResponse getMyRating(AppUser user) {
        UUID kernelUserId = requireKernelUserId(user);
        return MyRatingResponse.builder()
                .hasLiked(kernelRatingPort.hasLiked(kernelUserId, applicationId))
                .hasDisliked(kernelRatingPort.hasDisliked(kernelUserId, applicationId))
                .build();
    }

    private UUID requireKernelUserId(AppUser user) {
        if (user.getKernelUserId() == null) {
            throw new IllegalStateException("Compte non lié au kernel : impossible de noter l'application");
        }
        return user.getKernelUserId();
    }

    private String displayName(AppUser user) {
        String name = ((user.getFirstName() != null ? user.getFirstName() : "") + " "
                + (user.getLastName() != null ? user.getLastName() : "")).trim();
        if (name.isEmpty() && user.getEmail() != null) {
            name = user.getEmail().split("@")[0];
        }
        return name;
    }
}
