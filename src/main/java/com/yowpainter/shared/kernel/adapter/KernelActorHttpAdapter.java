package com.yowpainter.shared.kernel.adapter;

import com.yowpainter.shared.kernel.KernelClientException;
import com.yowpainter.shared.kernel.KernelHttpClient;
import com.yowpainter.shared.kernel.adapter.dto.KernelBusinessActorOnboardingRequestDto;
import com.yowpainter.shared.kernel.adapter.dto.KernelBusinessActorResponseDto;
import com.yowpainter.shared.kernel.port.KernelActorPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Slf4j
public class KernelActorHttpAdapter implements KernelActorPort {

    private final KernelHttpClient kernelHttpClient;

    public KernelActorHttpAdapter(KernelHttpClient kernelHttpClient) {
        this.kernelHttpClient = kernelHttpClient;
    }

    @Override
    public BusinessActorView submitOnboarding(OnboardingCommand command, String accessToken) {
        KernelBusinessActorResponseDto response = kernelHttpClient.post(
                "/api/actors/onboarding",
                new KernelBusinessActorOnboardingRequestDto(
                        command.code(),
                        command.name(),
                        command.businessId(),
                        command.niu(),
                        command.tradeRegistryNumber(),
                        command.website(),
                        command.contactPhone(),
                        command.businessAddress(),
                        command.businessProfile(),
                        "ART",
                        "OWNER",
                        true,
                        true,
                        false,
                        true
                ),
                KernelBusinessActorResponseDto.class,
                null,
                accessToken
        );
        return toView(response);
    }

    @Override
    public Optional<BusinessActorView> getMyBusinessActor(String accessToken) {
        try {
            KernelBusinessActorResponseDto response = kernelHttpClient.get(
                    "/api/actors/me",
                    KernelBusinessActorResponseDto.class,
                    null,
                    accessToken
            );
            return response == null ? Optional.empty() : Optional.of(toView(response));
        } catch (KernelClientException ex) {
            if (ex.statusCode() != null && ex.statusCode().value() == 404) {
                return Optional.empty();
            }
            throw ex;
        }
    }

    private BusinessActorView toView(KernelBusinessActorResponseDto response) {
        return new BusinessActorView(
                response.id(),
                response.actorId(),
                response.code(),
                response.name(),
                response.governanceStatus()
        );
    }
}
