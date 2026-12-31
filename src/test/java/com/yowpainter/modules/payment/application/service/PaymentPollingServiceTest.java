package com.yowpainter.modules.payment.application.service;

import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.shop.domain.port.out.PaymentRepositoryPort;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentPollingServiceTest {

    @Test
    void pollingWaitsUntilApplicationReady() {
        ArtistRepositoryPort artistRepository = mock(ArtistRepositoryPort.class);
        when(artistRepository.findByStatus("ACTIVE")).thenReturn(List.of());
        PaymentPollingService service = new PaymentPollingService(
                mock(PaymentRepositoryPort.class),
                mock(PaymentService.class),
                artistRepository,
                mock(TenantTransactionExecutor.class));

        service.pollPendingPayments();
        verifyNoInteractions(artistRepository);

        service.onApplicationReady();
        service.pollPendingPayments();
        verify(artistRepository).findByStatus("ACTIVE");
    }
}
