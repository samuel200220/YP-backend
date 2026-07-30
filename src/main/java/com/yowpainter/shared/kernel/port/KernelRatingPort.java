package com.yowpainter.shared.kernel.port;

import com.yowpainter.shared.kernel.adapter.dto.KernelCommentReplyResponseDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelCommentResponseDto;

import java.util.List;
import java.util.UUID;

/**
 * Port sortant vers le module d'évaluations du kernel (groupe {@code 14-vertical-apps},
 * préfixe {@code /api/v1/ratings}).
 * <p>
 * Le module cible n'importe quelle entité via le couple {@code (entityId, entityType)} :
 * l'application entière ({@code entityType = APPLICATION}) pour les avis globaux, ou une
 * œuvre ({@code entityType = ARTWORK}) pour les réactions et commentaires par œuvre.
 * Trois mécanismes <strong>indépendants</strong> : note chiffrée (0..5), like/dislike, et
 * commentaires (eux-mêmes pouvant recevoir des réponses à un seul niveau).
 * </p>
 */
public interface KernelRatingPort {

    String ENTITY_APPLICATION = "APPLICATION";
    String ENTITY_ARTWORK = "ARTWORK";

    // ── Notes (0..5) ──
    /** POST /api/v1/ratings/rate-application — note (score 0..5) + feedback optionnel. */
    void rate(UUID userId, UUID entityId, String entityType, int score, String feedback);

    // ── Likes / dislikes ──
    /** POST /api/v1/ratings/like-or-dislike — réaction binaire (remplace le vote précédent). */
    void likeOrDislike(UUID userId, UUID entityId, String entityType, boolean isLike);

    /** GET /api/v1/ratings/hasLiked */
    boolean hasLiked(UUID userId, UUID entityId);

    /** GET /api/v1/ratings/hasDisliked */
    boolean hasDisliked(UUID userId, UUID entityId);

    /** GET /api/v1/ratings/totalLikes */
    int getTotalLikes(UUID entityId);

    /** GET /api/v1/ratings/totalDislikes */
    int getTotalDislikes(UUID entityId);

    // ── Commentaires ──
    /** POST /api/v1/ratings/comments — ajoute un commentaire sur l'entité. */
    KernelCommentResponseDto createComment(String content, UUID commentByUser, String commentByName,
                                           UUID entityId, String entityType);

    /** GET /api/v1/ratings/comments/by-entityId — liste les commentaires de l'entité. */
    List<KernelCommentResponseDto> getComments(UUID entityId);

    /** DELETE /api/v1/ratings/comments/{commentId} */
    void deleteComment(UUID commentId);

    // ── Réponses aux commentaires (un seul niveau) ──
    /** POST /api/v1/ratings/comment_replies/{commentId} */
    KernelCommentReplyResponseDto replyToComment(UUID commentId, String content,
                                                 UUID replyByUserId, String replyByName);

    /** GET /api/v1/ratings/comment_replies/{commentId} */
    List<KernelCommentReplyResponseDto> getCommentReplies(UUID commentId);

    /** DELETE /api/v1/ratings/comment_replies/{replyId} */
    void deleteCommentReply(UUID replyId);
}
