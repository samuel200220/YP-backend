package com.yowpainter.modules.shop.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.shop.domain.model.Invoice;
import com.yowpainter.modules.shop.domain.model.Order;
import com.yowpainter.modules.shop.domain.port.out.InvoiceRepositoryPort;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.InvoiceResponse;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.OrderItemResponse;
import com.yowpainter.shared.context.OrganizationContext;
import com.yowpainter.shared.tenant.TenantTransactionExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceService {

    private final InvoiceRepositoryPort invoiceRepository;
    private final ArtistRepositoryPort artistRepository;
    private final AppUserRepositoryPort userRepository;
    private final TenantTransactionExecutor tenantTransactionExecutor;

    @Transactional
    public Invoice createInvoice(Order order) {
        Optional<Invoice> existing = invoiceRepository.findByOrderId(order.getId());
        if (existing.isPresent()) {
            return existing.get();
        }
        log.info("Generating invoice for order: {}", order.getId());

        String invoiceNumber = String.format("INV-%s-%s",
                System.currentTimeMillis(),
                UUID.randomUUID().toString().substring(0, 4).toUpperCase());

        Invoice invoice = Invoice.builder()
                .order(order)
                .invoiceNumber(invoiceNumber)
                .amount(order.getTotalAmount())
                .currency("XAF")
                .status("PENDING")
                .pdfUrl("/api/invoices/" + invoiceNumber + "/pdf")
                .build();

        return invoiceRepository.save(invoice);
    }

    public Optional<Invoice> getInvoice(UUID id) {
        return invoiceRepository.findById(id);
    }

    public Optional<Invoice> getInvoiceByOrderId(UUID orderId) {
        return invoiceRepository.findByOrderId(orderId);
    }

    /**
     * Liste toutes les factures d'un acheteur en balayant les schemas tenant actifs.
     */
    public List<InvoiceResponse> getInvoicesForBuyer(UUID buyerId) {
        List<InvoiceResponse> all = new ArrayList<>();
        for (Artist artist : artistRepository.findByStatus("ACTIVE")) {
            if (artist.getOrganizationId() == null) {
                continue;
            }
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                List<InvoiceResponse> tenantInvoices = tenantTransactionExecutor.execute(() ->
                        invoiceRepository.findByBuyerId(buyerId).stream()
                                .map(inv -> mapToResponse(inv, artist))
                                .collect(Collectors.toList())
                );
                all.addAll(tenantInvoices);
            } catch (Exception ex) {
                log.debug("Lecture factures ignoree pour tenant {}: {}", artist.getOrganizationId(), ex.getMessage());
            } finally {
                OrganizationContext.clear();
            }
        }
        all.sort((a, b) -> {
            if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
            if (a.getCreatedAt() == null) return 1;
            if (b.getCreatedAt() == null) return -1;
            return b.getCreatedAt().compareTo(a.getCreatedAt());
        });
        return all;
    }

    public List<InvoiceResponse> getInvoicesForArtist(Artist artist) {
        if (artist.getOrganizationId() == null) {
            return List.of();
        }
        OrganizationContext.setOrganizationId(artist.getOrganizationId());
        try {
            return tenantTransactionExecutor.execute(() ->
                    invoiceRepository.findByOrganizationId(artist.getOrganizationId()).stream()
                            .map(inv -> mapToResponse(inv, artist))
                            .collect(Collectors.toList())
            );
        } finally {
            OrganizationContext.clear();
        }
    }

    public Optional<InvoiceResponse> getInvoiceAcrossTenants(UUID id) {
        if (OrganizationContext.getOrganizationId() != null) {
            return tenantTransactionExecutor.execute(() ->
                    invoiceRepository.findById(id).map(inv -> mapToResponse(inv, null)));
        }
        for (Artist artist : artistRepository.findByStatus("ACTIVE")) {
            if (artist.getOrganizationId() == null) continue;
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                Optional<InvoiceResponse> found = tenantTransactionExecutor.execute(() ->
                        invoiceRepository.findById(id).map(inv -> mapToResponse(inv, artist)));
                if (found.isPresent()) return found;
            } catch (Exception ignored) {
            } finally {
                OrganizationContext.clear();
            }
        }
        return Optional.empty();
    }

    public Optional<InvoiceResponse> getInvoiceByNumberAcrossTenants(String invoiceNumber) {
        if (OrganizationContext.getOrganizationId() != null) {
            return tenantTransactionExecutor.execute(() ->
                    invoiceRepository.findByInvoiceNumber(invoiceNumber).map(inv -> mapToResponse(inv, null)));
        }
        for (Artist artist : artistRepository.findByStatus("ACTIVE")) {
            if (artist.getOrganizationId() == null) continue;
            try {
                OrganizationContext.setOrganizationId(artist.getOrganizationId());
                Optional<InvoiceResponse> found = tenantTransactionExecutor.execute(() ->
                        invoiceRepository.findByInvoiceNumber(invoiceNumber).map(inv -> mapToResponse(inv, artist)));
                if (found.isPresent()) return found;
            } catch (Exception ignored) {
            } finally {
                OrganizationContext.clear();
            }
        }
        return Optional.empty();
    }

    @Transactional
    public void markAsPaid(Invoice invoice) {
        invoice.setStatus("PAID");
        invoiceRepository.save(invoice);
    }

    @Transactional
    public void markAsCancelled(Invoice invoice) {
        invoice.setStatus("CANCELLED");
        invoiceRepository.save(invoice);
    }

    private InvoiceResponse mapToResponse(Invoice invoice, Artist artist) {
        Order order = invoice.getOrder();
        AppUser buyer = order != null && order.getBuyerId() != null
                ? userRepository.findById(order.getBuyerId()).orElse(null)
                : null;
        String buyerName = buyer != null
                ? ((buyer.getFirstName() != null ? buyer.getFirstName() : "") + " " + (buyer.getLastName() != null ? buyer.getLastName() : "")).trim()
                : "Client";
        String buyerEmail = buyer != null ? buyer.getEmail() : null;

        Artist resolvedArtist = artist;
        if (resolvedArtist == null && order != null && order.getOrganizationId() != null) {
            resolvedArtist = artistRepository.findByOrganizationId(order.getOrganizationId()).orElse(null);
        }

        List<OrderItemResponse> items = order == null ? List.of() : order.getItems().stream()
                .map(i -> OrderItemResponse.builder()
                        .productId(i.getProduct() != null ? i.getProduct().getId() : null)
                        .productName(i.getProduct() != null ? i.getProduct().getName() : "Oeuvre")
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .build())
                .collect(Collectors.toList());

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .orderId(order != null ? order.getId() : null)
                .order(order != null ? new InvoiceResponse.OrderRef(order.getId(), order.getBuyerId(), order.getOrganizationId()) : null)
                .invoiceNumber(invoice.getInvoiceNumber())
                .amount(invoice.getAmount())
                .currency(invoice.getCurrency())
                .status(invoice.getStatus())
                .pdfUrl(invoice.getPdfUrl())
                .buyerName(buyerName)
                .buyerEmail(buyerEmail)
                .artistName(resolvedArtist != null ? resolvedArtist.getArtistName() : "YowPainter")
                .organizationId(order != null ? order.getOrganizationId() : null)
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .items(items)
                .build();
    }
}
