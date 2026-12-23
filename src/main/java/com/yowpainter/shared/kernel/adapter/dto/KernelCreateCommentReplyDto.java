package com.yowpainter.shared.kernel.adapter.dto;

import java.util.UUID;

/**
 * Corps de POST /api/v1/ratings/comment_replies/{commentId} (kernel, module vertical-apps).
 * Une réponse est toujours rattachée à un commentaire existant (fil à un seul niveau).
 */
public record KernelCreateCommentReplyDto(
        String content,
        UUID replyByUserId,
        String replyByName
) {}
