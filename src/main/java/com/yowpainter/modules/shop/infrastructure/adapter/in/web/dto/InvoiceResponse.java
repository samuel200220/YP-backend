package com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceResponse {
    private UUID id;
    private UUID orderId;
    private OrderRef order;
    private String invoiceNumber;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String pdfUrl;
    private String buyerName;
    private String buyerEmail;
    private String artistName;
    private UUID organizationId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<OrderItemResponse> items;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class OrderRef {
        private UUID id;
        private UUID buyerId;
        private UUID organizationId;
    }
}
