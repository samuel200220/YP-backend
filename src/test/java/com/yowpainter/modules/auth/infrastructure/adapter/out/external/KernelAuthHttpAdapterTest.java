package com.yowpainter.modules.auth.infrastructure.adapter.out.external;

import com.yowpainter.config.KernelProperties;
import com.yowpainter.modules.auth.application.port.out.KernelAuthPort;
import com.yowpainter.shared.kernel.KernelHttpClient;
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
    void signUpWithContext_withSelectionToken_shouldNotIncludeTenantId() {
        KernelAuthPort.ContextualSignUpCommand command = new KernelAuthPort.ContextualSignUpCommand(
                "selection-token-123",
                "context-456",
                "Alice",
                "Smith",
                "alice@example.com",
                "Password123!",
                "BUSINESS",
                "ART",
                Map.of("platform", "yowpainter")
        );

        adapter.signUpWithContext(command);

        ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
        verify(kernelHttpClient).post(eq("/api/auth/sign-up"), bodyCaptor.capture(), any());

        Map<String, Object> body = bodyCaptor.getValue();
        assertThat(body).doesNotContainKey("tenantId");
        assertThat(body).containsEntry("signUpSelectionToken", "selection-token-123");
        assertThat(body).containsEntry("contextId", "context-456");
        assertThat(body).containsEntry("email", "alice@example.com");
        assertThat(body).containsEntry("username", "alice.example.com");
    }

    @Test
    void signUpWithContext_withoutSelectionToken_shouldNotIncludeTenantIdForNewTenantProvisioning() {
        KernelAuthPort.ContextualSignUpCommand command = new KernelAuthPort.ContextualSignUpCommand(
                null,
                null,
                "Bob",
                "Jones",
                "bob@example.com",
                "Password123!",
                "PROSPECT",
                null,
                Map.of()
        );

        adapter.signUpWithContext(command);

        ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
        verify(kernelHttpClient).post(eq("/api/auth/sign-up"), bodyCaptor.capture(), any());

        Map<String, Object> body = bodyCaptor.getValue();
        assertThat(body).doesNotContainKey("tenantId");
        assertThat(body).doesNotContainKey("signUpSelectionToken");
        assertThat(body).doesNotContainKey("contextId");
        assertThat(body).containsEntry("email", "bob@example.com");
    }
}
