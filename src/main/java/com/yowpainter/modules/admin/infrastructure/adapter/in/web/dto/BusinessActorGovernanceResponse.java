package com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto;

import lombok.Builder;

import java.util.UUID;

/** Vue admin d'un Business Actor à gouverner (kernel + enrichissement local YowPainter). */
@Builder
public record BusinessActorGovernanceResponse(
        UUID businessActorId,
        UUID actorId,
        String code,
        String name,
        String governanceStatus,
        String niu,
        String tradeRegistryNumber,
        String artistEmail,
        String localStatus
) {
}
