package com.yowpainter.modules.auth.application.service;

import com.yowpainter.modules.auth.application.port.out.KernelAuthPort;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.AuthResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class KernelAuthMapperTest {

    @Test
    void pendingEmailUsesConfiguredKernelBaseUrl() {
        AuthResponse response = KernelAuthMapper.toAuthResponse(
                loginResult(false),
                AppUser.builder()
                        .email("buyer@example.test")
                        .role(UserRole.ROLE_BUYER)
                        .build(),
                "http://localhost:8180/kernel-api/"
        );

        assertThat(response.getKernelVerificationUrl()).isEqualTo("http://localhost:8180");
    }

    @Test
    void verifiedUserDoesNotReceiveKernelVerificationUrl() {
        AuthResponse response = KernelAuthMapper.toAuthResponse(
                loginResult(true),
                AppUser.builder()
                        .email("buyer@example.test")
                        .role(UserRole.ROLE_BUYER)
                        .build(),
                "http://localhost:8180/kernel-api"
        );

        assertThat(response.getKernelVerificationUrl()).isNull();
    }

    private KernelAuthPort.KernelLoginResult loginResult(boolean emailVerified) {
        return new KernelAuthPort.KernelLoginResult(
                null,
                null,
                null,
                null,
                "buyer@example.test",
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                null,
                null,
                null,
                emailVerified,
                null,
                false,
                null,
                false,
                null,
                null,
                null,
                null,
                0,
                List.of(),
                Set.of()
        );
    }
}
