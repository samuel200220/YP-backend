package com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MyRatingResponse {
    private boolean hasLiked;
    private boolean hasDisliked;
}
