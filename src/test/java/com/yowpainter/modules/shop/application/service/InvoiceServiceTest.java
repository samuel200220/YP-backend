package com.yowpainter.modules.shop.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.shop.domain.model.Invoice;
import com.yowpainter.modules.shop.domain.model.Order;
import com.yowpainter.modules.shop.domain.model.OrderStatus;
import com.yowpainter.modules.shop.domain.port.out.InvoiceRepositoryPort;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.InvoiceResponse;
import com.yowpainter.shared.context.OrganizationContext;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InvoiceServiceTest {

    @Mock private InvoiceRepositoryPort invoiceRepository;
    @Mock private ArtistRepositoryPort artistRepository;
    @Mock private AppUserRepositoryPort userRepository;
    @Mock private TenantTransactionExecutor tenantTransactionExecutor;

    @InjectMocks
    private InvoiceService invoiceService;

    @BeforeEach
    void setUp() {
        lenient().when(tenantTransactionExecutor.execute(any(Supplier.class)))
                .thenAnswer(inv -> ((Supplier<?>) inv.getArgument(0)).get());
    }

    @AfterEach
    void tearDown() {
        OrganizationContext.clear();
    }

    @Test
    void getInvoicesForBuyer_shouldScanActiveArtistTenantsAndMapInvoices() {
        UUID buyerId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        Artist artist = Artist.builder()
                .artistName("Atelier Test")
                .organizationId(orgId)
                .status("ACTIVE")
                .build();
        artist.setId(UUID.randomUUID());

        AppUser buyer = AppUser.builder()
                .firstName("Claire")
                .lastName("Martin")
                .email("claire@example.com")
                .build();
        buyer.setId(buyerId);

        Order order = Order.builder()
                .id(UUID.randomUUID())
                .buyerId(buyerId)
                .organizationId(orgId)
                .status(OrderStatus.PAID)
                .totalAmount(new BigDecimal("25000"))
                .build();

        Invoice invoice = Invoice.builder()
                .id(UUID.randomUUID())
                .order(order)
                .invoiceNumber("INV-1234")
                .amount(new BigDecimal("25000"))
                .currency("XAF")
                .status("PAID")
                .pdfUrl("/api/invoices/INV-1234/pdf")
                .build();

        when(artistRepository.findByStatus("ACTIVE")).thenReturn(List.of(artist));
        when(invoiceRepository.findByBuyerId(buyerId)).thenReturn(List.of(invoice));
        when(userRepository.findById(buyerId)).thenReturn(Optional.of(buyer));

        List<InvoiceResponse> results = invoiceService.getInvoicesForBuyer(buyerId);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getInvoiceNumber()).isEqualTo("INV-1234");
        assertThat(results.get(0).getOrderId()).isEqualTo(order.getId());
        assertThat(results.get(0).getArtistName()).isEqualTo("Atelier Test");
        assertThat(results.get(0).getBuyerEmail()).isEqualTo("claire@example.com");
    }
}
