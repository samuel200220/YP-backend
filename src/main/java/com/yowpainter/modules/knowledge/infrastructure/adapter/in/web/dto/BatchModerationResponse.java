package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

/** Resultat d'un traitement en lot : chaque entree est traitee independamment. */
@Data
@Builder
public class BatchModerationResponse {
    private List<UUID> processed;
    private List<Failure> failed;

    @Data
    @Builder
    public static class Failure {
        private UUID id;
        private String message;
    }
}
