package com.yowpainter.modules.artwork.application.service;

import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkCommentReplyResponse;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkRatingCommentResponse;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkReactionResponse;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.shared.kernel.adapter.dto.KernelCommentReplyResponseDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelCommentResponseDto;
import com.yowpainter.shared.kernel.port.KernelRatingPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Réactions (like/dislike + note) et commentaires <strong>par œuvre</strong>, délégués au module
 * d'évaluations du kernel ({@code /api/v1/ratings}). Chaque opération est keyée sur
 * {@code entityId = artworkId} et {@code entityType} configurable (défaut {@code ARTWORK}).
 * <p>
 * Le rapprochement œuvre ↔ réactions se fait côté application : le module ratings ne stocke pas
 * de clé étrangère, il suffit de fournir l'UUID de l'œuvre. Le {@code userId} transmis au kernel
 * est le {@code kernelUserId} de l'utilisateur connecté.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArtworkRatingService {

    private final KernelRatingPort kernelRatingPort;

    /**
     * Type d'entité kernel utilisé pour les œuvres. Configurable car l'enum {@code entityType}
     * du kernel déployé peut différer (le guide liste 8 types ; toute valeur non acceptée est
     * rejetée par le kernel). À aligner sur l'enum réel du kernel cible si besoin.
     */
    @Value("${app.rating.artwork-entity-type:ARTWORK}")
    private String artworkEntityType;

    // ── Likes / dislikes / note ──
    public void like(AppUser user, UUID artworkId, boolean isLike) {
        kernelRatingPort.likeOrDislike(requireKernelUserId(user), artworkId, artworkEntityType, isLike);
    }

    public void rate(AppUser user, UUID artworkId, int score, String feedback) {
        if (score < 0 || score > 5) {
            throw new IllegalArgumentException("La note doit être comprise entre 0 et 5");
        }
        kernelRatingPort.rate(requireKernelUserId(user), artworkId, artworkEntityType, score, feedback);
    }

    public ArtworkReactionResponse getReactions(AppUser user, UUID artworkId) {
        UUID kernelUserId = user != null ? user.getKernelUserId() : null;
        boolean hasLiked = kernelUserId != null && kernelRatingPort.hasLiked(kernelUserId, artworkId);
        boolean hasDisliked = kernelUserId != null && kernelRatingPort.hasDisliked(kernelUserId, artworkId);
        return new ArtworkReactionResponse(
                kernelRatingPort.getTotalLikes(artworkId),
                kernelRatingPort.getTotalDislikes(artworkId),
                hasLiked,
                hasDisliked
        );
    }

    // ── Commentaires ──
    public ArtworkRatingCommentResponse addComment(AppUser user, UUID artworkId, String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Le contenu du commentaire est requis");
        }
        KernelCommentResponseDto created = kernelRatingPort.createComment(
                content.trim(), requireKernelUserId(user), displayName(user), artworkId, artworkEntityType);
        return toCommentResponse(created);
    }

    public List<ArtworkRatingCommentResponse> getComments(UUID artworkId) {
        return kernelRatingPort.getComments(artworkId).stream()
                .sorted(Comparator.comparing(KernelCommentResponseDto::createdAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toCommentResponse)
                .toList();
    }

    public void deleteComment(UUID commentId) {
        kernelRatingPort.deleteComment(commentId);
    }

    // ── Réponses ──
    public ArtworkCommentReplyResponse replyToComment(AppUser user, UUID commentId, String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Le contenu de la réponse est requis");
        }
        KernelCommentReplyResponseDto created = kernelRatingPort.replyToComment(
                commentId, content.trim(), requireKernelUserId(user), displayName(user));
        return toReplyResponse(created);
    }

    public List<ArtworkCommentReplyResponse> getReplies(UUID commentId) {
        return kernelRatingPort.getCommentReplies(commentId).stream()
                .sorted(Comparator.comparing(KernelCommentReplyResponseDto::createdAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toReplyResponse)
                .toList();
    }

    public void deleteReply(UUID replyId) {
        kernelRatingPort.deleteCommentReply(replyId);
    }

    // ── Mapping ──
    private ArtworkRatingCommentResponse toCommentResponse(KernelCommentResponseDto c) {
        return new ArtworkRatingCommentResponse(
                c.id(), c.commentByName(), c.commentByUser(), c.content(), c.createdAt(), c.updatedAt());
    }

    private ArtworkCommentReplyResponse toReplyResponse(KernelCommentReplyResponseDto r) {
        return new ArtworkCommentReplyResponse(
                r.id(), r.commentId(), r.replyByName(), r.replyByUserId(), r.content(), r.createdAt());
    }

    private UUID requireKernelUserId(AppUser user) {
        if (user == null || user.getKernelUserId() == null) {
            throw new IllegalStateException("Compte non lié au kernel : action impossible");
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
