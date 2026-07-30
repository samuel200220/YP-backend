package com.yowpainter.shared.kernel.adapter;

import com.yowpainter.shared.kernel.KernelHttpClient;
import com.yowpainter.shared.kernel.adapter.dto.KernelCreateOrganizationRequestDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelOrganizationResponseDto;
import com.yowpainter.shared.kernel.port.KernelOrganizationPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class KernelOrganizationHttpAdapter implements KernelOrganizationPort {

    private final KernelHttpClient kernelHttpClient;

    public KernelOrganizationHttpAdapter(KernelHttpClient kernelHttpClient) {
        this.kernelHttpClient = kernelHttpClient;
    }

    @Override
    public OrganizationView createOrganization(CreateOrganizationCommand command, String accessToken) {
        com.yowpainter.shared.kernel.JwtTokenParser.JwtTokenInfo info =
                com.yowpainter.shared.kernel.JwtTokenParser.parseToken(accessToken);
        log.info("[JWT-AUDIT] Pre-request API: POST /api/organizations. actorId={}, userId={}, tenantId={}, roles={}, adm={}",
                info.actorId(), info.userId(), info.tenantId(), info.roles(), info.adm());

        KernelOrganizationResponseDto response = kernelHttpClient.post(
                "/api/organizations",
                new KernelCreateOrganizationRequestDto(
                        command.businessActorId(),
                        command.code(),
                        "FREELANCE",
                        true,
                        command.email(),
                        command.shortName(),
                        command.longName()
                ),
                KernelOrganizationResponseDto.class,
                null,
                accessToken
        );
        return new OrganizationView(response.id(), response.businessActorId(), response.code(),
                response.shortName(), response.longName());
    }
}
