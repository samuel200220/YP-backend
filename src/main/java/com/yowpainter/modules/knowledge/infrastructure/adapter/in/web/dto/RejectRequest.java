package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RejectRequest {
    /** Motif communique a l'auteur (facultatif). */
    @Size(max = 2000)
    private String reason;
}
