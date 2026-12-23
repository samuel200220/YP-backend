package com.yowpainter.shared.kernel.adapter;

import com.yowpainter.shared.kernel.KernelHttpClient;
import com.yowpainter.shared.kernel.adapter.dto.KernelGovernanceDecisionRequestDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelGovernedBusinessActorDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelGovernedOrganizationDto;
import com.yowpainter.shared.kernel.port.KernelGovernancePort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Adaptateur HTTP vers la gouvernance kernel ({@code /api/administration/governance/*}).
 * <p>
 * Les appels reposent sur le <strong>contexte ambiant</strong> ({@code RequestContext}) : le JWT
 * de l'admin YowPainter connecté est relayé tel quel au kernel. Aucun compte technique.
 * </p>
 */
@Component
public class KernelGovernanceHttpAdapter implements KernelGovernancePort {

    private static final String BASE = "/api/administration/governance";

    private final KernelHttpClient kernelHttpClient;

    public KernelGovernanceHttpAdapter(KernelHttpClient kernelHttpClient) {
        this.kernelHttpClient = kernelHttpClient;
    }

    @Override
    public List<GovernedBusinessActor> listBusinessActors(String status) {
        List<KernelGovernedBusinessActorDto> results = kernelHttpClient.getListWithQuery(
                BASE + "/business-actors",
                status == null || status.isBlank() ? Map.of() : Map.of("status", status),
                KernelGovernedBusinessActorDto.class,
                null
        );
        return results == null ? List.of() : results.stream().map(this::toView).toList();
    }

    @Override
    public GovernedBusinessActor governBusinessActor(UUID businessActorId, String action, String reason) {
        KernelGovernedBusinessActorDto dto = kernelHttpClient.post(
                BASE + "/business-actors/" + businessActorId,
                new KernelGovernanceDecisionRequestDto(action, reason),
                KernelGovernedBusinessActorDto.class,
                null
        );
        return toView(dto);
    }

    @Override
    public List<GovernedOrganization> listOrganizations(String status) {
        List<KernelGovernedOrganizationDto> results = kernelHttpClient.getListWithQuery(
                BASE + "/organizations",
                status == null || status.isBlank() ? Map.of() : Map.of("status", status),
                KernelGovernedOrganizationDto.class,
                null
        );
        return results == null ? List.of() : results.stream().map(this::toView).toList();
    }

    @Override
    public GovernedOrganization governOrganization(UUID organizationId, String action, String reason) {
        KernelGovernedOrganizationDto dto = kernelHttpClient.post(
                BASE + "/organizations/" + organizationId,
                new KernelGovernanceDecisionRequestDto(action, reason),
                KernelGovernedOrganizationDto.class,
                organizationId
        );
        return toView(dto);
    }

    private GovernedBusinessActor toView(KernelGovernedBusinessActorDto dto) {
        return new GovernedBusinessActor(
                dto.id(), dto.actorId(), dto.code(), dto.name(),
                dto.governanceStatus(), dto.niu(), dto.tradeRegistryNumber());
    }

    private GovernedOrganization toView(KernelGovernedOrganizationDto dto) {
        return new GovernedOrganization(
                dto.id(), dto.businessActorId(), dto.code(), dto.shortName(), dto.longName(), dto.status());
    }
}
