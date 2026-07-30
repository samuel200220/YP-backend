package com.yowpainter.shared.kernel.adapter.dto;

import java.util.UUID;

/**
 * Corps de POST /api/v1/ratings/comments (kernel, module vertical-apps).
 * Miroir de {@code CommentDTO}.
 */
public record KernelCreateCommentDto(
        String content,
        UUID commentByUser,
        String commentByName,
        UUID entityId,
        String entityType
) {}
