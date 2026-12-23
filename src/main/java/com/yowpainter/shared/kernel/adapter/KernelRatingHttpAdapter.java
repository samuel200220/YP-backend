package com.yowpainter.shared.kernel.adapter;

import com.yowpainter.shared.kernel.KernelHttpClient;
import com.yowpainter.shared.kernel.adapter.dto.KernelCommentReplyResponseDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelCommentResponseDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelCreateCommentDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelCreateCommentReplyDto;
import com.yowpainter.shared.kernel.port.KernelRatingPort;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Adaptateur HTTP vers /api/v1/ratings (kernel, module vertical-apps).
 * <p>
 * Endpoints à réponses <strong>brutes</strong> (string/boolean/integer/array/objet),
 * non enveloppées dans {@code ApiResponse} : on passe donc par les variantes
 * {@code *Raw} de {@link KernelHttpClient}. Auth server-to-server
 * (X-Client-Id/X-Api-Key) + bearer utilisateur du RequestContext transmis
 * automatiquement. La portée est le tenant plateforme (X-Tenant-Id), pas une
 * organisation : on passe donc {@code organizationId = null}.
 * </p>
 */
@Component
public class KernelRatingHttpAdapter implements KernelRatingPort {

    private static final String BASE = "/api/v1/ratings";

    private final KernelHttpClient kernelHttpClient;

    public KernelRatingHttpAdapter(KernelHttpClient kernelHttpClient) {
        this.kernelHttpClient = kernelHttpClient;
    }

    private static String enc(Object v) {
        return URLEncoder.encode(String.valueOf(v), StandardCharsets.UTF_8);
    }

    // ── Notes ──
    @Override
    public void rate(UUID userId, UUID entityId, String entityType, int score, String feedback) {
        StringBuilder uri = new StringBuilder(BASE).append("/rate-application")
                .append("?userId=").append(enc(userId))
                .append("&entityId=").append(enc(entityId))
                .append("&entityType=").append(enc(entityType))
                .append("&score=").append(score);
        if (feedback != null && !feedback.isBlank()) {
            uri.append("&feedback=").append(enc(feedback));
        }
        kernelHttpClient.postRaw(uri.toString(), null, String.class, null);
    }

    // ── Likes / dislikes ──
    @Override
    public void likeOrDislike(UUID userId, UUID entityId, String entityType, boolean isLike) {
        String uri = BASE + "/like-or-dislike"
                + "?userId=" + enc(userId)
                + "&entityId=" + enc(entityId)
                + "&entityType=" + enc(entityType)
                + "&isLike=" + isLike;
        kernelHttpClient.postRaw(uri, null, String.class, null);
    }

    @Override
    public boolean hasLiked(UUID userId, UUID entityId) {
        String uri = BASE + "/hasLiked?userId=" + enc(userId) + "&entityId=" + enc(entityId);
        return Boolean.TRUE.equals(kernelHttpClient.getRaw(uri, Boolean.class, null));
    }

    @Override
    public boolean hasDisliked(UUID userId, UUID entityId) {
        String uri = BASE + "/hasDisliked?userId=" + enc(userId) + "&entityId=" + enc(entityId);
        return Boolean.TRUE.equals(kernelHttpClient.getRaw(uri, Boolean.class, null));
    }

    @Override
    public int getTotalLikes(UUID entityId) {
        Integer n = kernelHttpClient.getRaw(BASE + "/totalLikes?entityId=" + enc(entityId), Integer.class, null);
        return n == null ? 0 : n;
    }

    @Override
    public int getTotalDislikes(UUID entityId) {
        Integer n = kernelHttpClient.getRaw(BASE + "/totalDislikes?entityId=" + enc(entityId), Integer.class, null);
        return n == null ? 0 : n;
    }

    // ── Commentaires ──
    @Override
    public KernelCommentResponseDto createComment(String content, UUID commentByUser, String commentByName,
                                                  UUID entityId, String entityType) {
        KernelCreateCommentDto body = new KernelCreateCommentDto(
                content, commentByUser, commentByName, entityId, entityType);
        return kernelHttpClient.postRaw(BASE + "/comments", body, KernelCommentResponseDto.class, null);
    }

    @Override
    public List<KernelCommentResponseDto> getComments(UUID entityId) {
        String uri = BASE + "/comments/by-entityId?entityId=" + enc(entityId);
        return kernelHttpClient.getRawList(uri, KernelCommentResponseDto.class, null);
    }

    @Override
    public void deleteComment(UUID commentId) {
        kernelHttpClient.deleteRaw(BASE + "/comments/" + enc(commentId), null);
    }

    // ── Réponses aux commentaires ──
    @Override
    public KernelCommentReplyResponseDto replyToComment(UUID commentId, String content,
                                                        UUID replyByUserId, String replyByName) {
        KernelCreateCommentReplyDto body = new KernelCreateCommentReplyDto(content, replyByUserId, replyByName);
        return kernelHttpClient.postRaw(
                BASE + "/comment_replies/" + enc(commentId), body, KernelCommentReplyResponseDto.class, null);
    }

    @Override
    public List<KernelCommentReplyResponseDto> getCommentReplies(UUID commentId) {
        return kernelHttpClient.getRawList(
                BASE + "/comment_replies/" + enc(commentId), KernelCommentReplyResponseDto.class, null);
    }

    @Override
    public void deleteCommentReply(UUID replyId) {
        kernelHttpClient.deleteRaw(BASE + "/comment_replies/" + enc(replyId), null);
    }
}
