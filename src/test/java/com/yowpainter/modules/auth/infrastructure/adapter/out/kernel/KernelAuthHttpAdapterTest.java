package com.yowpainter.modules.auth.infrastructure.adapter.out.kernel;

import com.yowpainter.config.KernelProperties;
import com.yowpainter.modules.auth.application.port.out.KernelAuthPort;
import com.yowpainter.modules.auth.infrastructure.adapter.out.kernel.dto.KernelContextualSignUpRequestDto;
import com.yowpainter.shared.kernel.KernelHttpClient;
import com.yowpainter.shared.kernel.KernelUsernameUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KernelAuthHttpAdapterTest {

    @Mock
    private KernelHttpClient kernelHttpClient;

    @Mock
    private KernelProperties kernelProperties;

    private KernelAuthHttpAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new KernelAuthHttpAdapter(kernelHttpClient, kernelProperties);
    }

    @Test
    void signUpWithContext_shouldSendKernelValidUsernameDerivedFromEmail() {
        when(kernelProperties.tenantId()).thenReturn("11111111-1111-1111-1111-111111111111");

        KernelAuthPort.ContextualSignUpCommand command = new KernelAuthPort.ContextualSignUpCommand(
                "selection-token-123",
                "context-456",
                "TAGATSING",
                "Sean",
                "seanftagat@gmail.com",
                "Seanartiste2*",
                "BUSINESS",
                "ART",
                Map.of("platform", "yowpainter")
        );

        adapter.signUpWithContext(command);

        ArgumentCaptor<KernelContextualSignUpRequestDto> bodyCaptor =
                ArgumentCaptor.forClass(KernelContextualSignUpRequestDto.class);
        verify(kernelHttpClient).post(eq("/api/auth/sign-up"), bodyCaptor.capture(), any());

        KernelContextualSignUpRequestDto body = bodyCaptor.getValue();
        assertThat(body.email()).isEqualTo("seanftagat@gmail.com");
        assertThat(body.username())
                .isEqualTo("seanftagat.gmail.com")
                .matches(KernelUsernameUtils.KERNEL_USERNAME_PATTERN);
    }
}
