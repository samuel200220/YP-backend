package com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto;

import lombok.Builder;

import java.util.UUID;

/** Vue admin d'une organisation à gouverner (kernel + enrichissement local YowPainter). */
@Builder
public record OrganizationGovernanceResponse(
        UUID organizationId,
        UUID businessActorId,
        String code,
        String shortName,
        String longName,
        String status,
        String artistEmail,
        String localStatus
) {
}
