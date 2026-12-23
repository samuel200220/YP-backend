package com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AppRatingStatsResponse {
    private int totalLikes;
    private int totalDislikes;
}
