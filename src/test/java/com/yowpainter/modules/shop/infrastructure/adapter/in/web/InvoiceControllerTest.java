package com.yowpainter.modules.shop.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.shop.application.service.InvoiceService;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.InvoiceResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
class InvoiceControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private InvoiceService invoiceService;
    @MockitoBean private AuthenticatedUserResolver userResolver;

    @Test
    @WithMockUser(roles = "BUYER")
    void buyerCanListPurchasesAndRetrieveOwnedInvoice() throws Exception {
        UUID buyerId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        AppUser buyer = AppUser.builder().id(buyerId).role(UserRole.ROLE_BUYER).build();
        InvoiceResponse invoice = invoice(invoiceId, buyerId, UUID.randomUUID());
        when(userResolver.requireUser(any())).thenReturn(buyer);
        when(invoiceService.getInvoicesForBuyer(buyerId)).thenReturn(List.of(invoice));
        when(invoiceService.getInvoiceAcrossTenants(invoiceId)).thenReturn(Optional.of(invoice));

        mockMvc.perform(get("/api/invoices/my-purchases")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].invoiceNumber").value("INV-2026-001"));
        mockMvc.perform(get("/api/invoices/" + invoiceId)
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceNumber").value("INV-2026-001"));

        verify(invoiceService).getInvoicesForBuyer(buyerId);
        verify(invoiceService).getInvoiceAcrossTenants(invoiceId);
    }

    @Test
    @WithMockUser(roles = "BUYER")
    void buyerCannotReadAnotherBuyersInvoice() throws Exception {
        UUID buyerId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        when(userResolver.requireUser(any())).thenReturn(
                AppUser.builder().id(buyerId).role(UserRole.ROLE_BUYER).build());
        when(invoiceService.getInvoiceAcrossTenants(invoiceId))
                .thenReturn(Optional.of(invoice(invoiceId, UUID.randomUUID(), UUID.randomUUID())));

        mockMvc.perform(get("/api/invoices/" + invoiceId)
                .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ARTIST")
    void artistCanListSalesAndReadInvoiceForOwnOrganization() throws Exception {
        UUID organizationId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        Artist artist = Artist.builder().organizationId(organizationId).build();
        UUID artistId = UUID.randomUUID();
        when(userResolver.requireArtist(any())).thenReturn(artist);
        when(userResolver.requireUser(any())).thenReturn(
                AppUser.builder().id(artistId).role(UserRole.ROLE_ARTIST).build());
        InvoiceResponse invoice = invoice(invoiceId, UUID.randomUUID(), organizationId);
        when(invoiceService.getInvoicesForArtist(artist)).thenReturn(List.of(invoice));
        when(invoiceService.getInvoiceAcrossTenants(invoiceId)).thenReturn(Optional.of(invoice));

        mockMvc.perform(get("/api/invoices/my-sales")
                        .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].invoiceNumber").value("INV-2026-001"));
        mockMvc.perform(get("/api/invoices/" + invoiceId)
                .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))).andExpect(status().isOk());
        verify(invoiceService).getInvoicesForArtist(artist);
    }

    @Test
    void privateInvoiceListingsAndDetailsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/invoices/my-purchases")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/invoices/my-sales")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/invoices/" + UUID.randomUUID())).andExpect(status().isForbidden());
    }

    @Test
    void pdfDownloadReturnsAnInvoicePdf() throws Exception {
        UUID buyerId = UUID.randomUUID();
        when(userResolver.requireUser(any())).thenReturn(
                AppUser.builder().id(buyerId).role(UserRole.ROLE_BUYER).build());
        when(invoiceService.getInvoiceByNumberAcrossTenants("INV-42"))
                .thenReturn(Optional.of(invoice(UUID.randomUUID(), buyerId, UUID.randomUUID(), "INV-42")));

        mockMvc.perform(get("/api/invoices/INV-42/pdf")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=INV-42.pdf"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("%PDF-1.4")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("YOWPAINTER - FACTURE OFFICIELLE")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("INV-42")));
    }

    private InvoiceResponse invoice(UUID invoiceId, UUID buyerId, UUID organizationId) {
        return invoice(invoiceId, buyerId, organizationId, "INV-2026-001");
    }

    private InvoiceResponse invoice(UUID invoiceId, UUID buyerId, UUID organizationId, String invoiceNumber) {
        return InvoiceResponse.builder()
                .id(invoiceId)
                .orderId(invoiceId)
                .order(new InvoiceResponse.OrderRef(invoiceId, buyerId, organizationId))
                .invoiceNumber(invoiceNumber)
                .amount(new BigDecimal("35.00"))
                .currency("XAF")
                .status("PAID")
                .organizationId(organizationId)
                .build();
    }
}
