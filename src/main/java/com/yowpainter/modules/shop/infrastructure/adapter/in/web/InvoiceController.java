package com.yowpainter.modules.shop.infrastructure.adapter.in.web;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.shop.application.service.InvoiceService;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.InvoiceResponse;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.OrderItemResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Invoices", description = "Endpoints de gestion et consultation des factures")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @GetMapping("/my-purchases")
    @PreAuthorize("hasRole('BUYER') or hasRole('ARTIST')")
    @Operation(summary = "Consulter ses factures d'achat (Acheteur)")
    public ResponseEntity<List<InvoiceResponse>> getMyPurchases(Authentication authentication) {
        AppUser buyer = authenticatedUserResolver.requireUser(authentication);
        return ResponseEntity.ok(invoiceService.getInvoicesForBuyer(buyer.getId()));
    }

    @GetMapping("/my-sales")
    @PreAuthorize("hasRole('ARTIST')")
    @Operation(summary = "Consulter ses factures de vente (Artiste)")
    public ResponseEntity<List<InvoiceResponse>> getMySales(Authentication authentication) {
        Artist artist = authenticatedUserResolver.requireArtist(authentication);
        return ResponseEntity.ok(invoiceService.getInvoicesForArtist(artist));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consulter les details d'une facture spécifique")
    public ResponseEntity<InvoiceResponse> getInvoice(@PathVariable UUID id, Authentication authentication) {
        AppUser user = authenticatedUserResolver.requireUser(authentication);
        InvoiceResponse invoice = invoiceService.getInvoiceAcrossTenants(id)
                .orElseThrow(() -> new IllegalArgumentException("Facture introuvable"));

        if (!hasAccess(user, invoice)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(invoice);
    }

    @GetMapping("/{invoiceNumber}/pdf")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Telecharger la facture au format PDF")
    public ResponseEntity<byte[]> downloadInvoicePdf(
            @PathVariable String invoiceNumber,
            Authentication authentication) {
        AppUser user = authenticatedUserResolver.requireUser(authentication);
        InvoiceResponse invoice = invoiceService.getInvoiceByNumberAcrossTenants(invoiceNumber)
                .orElseThrow(() -> new IllegalArgumentException("Facture introuvable"));

        if (!hasAccess(user, invoice)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        byte[] pdfBytes = generateInvoicePdf(invoice);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=" + invoiceNumber + ".pdf")
                .body(pdfBytes);
    }

    private boolean hasAccess(AppUser user, InvoiceResponse invoice) {
        if (user.getRole() == UserRole.ROLE_ADMIN) {
            return true;
        }
        if (invoice.getOrder() != null && user.getId().equals(invoice.getOrder().getBuyerId())) {
            return true;
        }
        if (user.getRole() == UserRole.ROLE_ARTIST && invoice.getOrganizationId() != null) {
            Artist artist = authenticatedUserResolver.requireArtist(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication());
            return artist.getOrganizationId() != null && artist.getOrganizationId().equals(invoice.getOrganizationId());
        }
        return false;
    }

    /**
     * Genere un PDF 1.4 valide avec table xref exacte contenant les donnees
     * reelles de la facture.
     */
    private byte[] generateInvoicePdf(InvoiceResponse invoice) {
        List<String> lines = new ArrayList<>();
        lines.add("YOWPAINTER - FACTURE OFFICIELLE");
        lines.add("==========================================");
        lines.add("Numero      : " + safePdf(invoice.getInvoiceNumber()));
        lines.add("Statut      : " + safePdf(invoice.getStatus()));
        lines.add("Date        : " + (invoice.getCreatedAt() != null
                ? invoice.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                : "N/A"));
        lines.add("Commande    : " + (invoice.getOrderId() != null ? invoice.getOrderId().toString() : "N/A"));
        lines.add("Artiste     : " + safePdf(invoice.getArtistName()));
        lines.add("Acheteur    : " + safePdf(invoice.getBuyerName())
                + (invoice.getBuyerEmail() != null ? " (" + safePdf(invoice.getBuyerEmail()) + ")" : ""));
        lines.add("------------------------------------------");
        lines.add("Articles :");
        if (invoice.getItems() != null) {
            for (OrderItemResponse item : invoice.getItems()) {
                lines.add(" - " + safePdf(item.getProductName()) + " x" + item.getQuantity()
                        + " : " + item.getUnitPrice() + " " + safePdf(invoice.getCurrency()));
            }
        }
        lines.add("------------------------------------------");
        lines.add("TOTAL PAYE  : " + invoice.getAmount() + " " + safePdf(invoice.getCurrency()));

        StringBuilder stream = new StringBuilder("BT\n/F1 11 Tf\n50 780 Td\n16 TL\n");
        for (int i = 0; i < lines.size(); i++) {
            String text = lines.get(i).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
            if (i == 0) {
                stream.append("(").append(text).append(") Tj\n");
            } else {
                stream.append("T* (").append(text).append(") Tj\n");
            }
        }
        stream.append("ET");
        byte[] streamBytes = stream.toString().getBytes(StandardCharsets.ISO_8859_1);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        writeAscii(out, "%PDF-1.4\n");

        offsets.add(out.size());
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "5 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
        out.writeBytes(streamBytes);
        writeAscii(out, "\nendstream\nendobj\n");

        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 6\n0000000000 65535 f \n");
        for (int off : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", off));
        }
        writeAscii(out, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF");
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }

    private String safePdf(String value) {
        if (value == null) return "";
        return value
                .replace("é", "e").replace("è", "e").replace("ê", "e")
                .replace("à", "a").replace("â", "a")
                .replace("î", "i").replace("ï", "i")
                .replace("ô", "o").replace("ù", "u").replace("û", "u")
                .replace("ç", "c").replace("É", "E").replace("È", "E");
    }
}
