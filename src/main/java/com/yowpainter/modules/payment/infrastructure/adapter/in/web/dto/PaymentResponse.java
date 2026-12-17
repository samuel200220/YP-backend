package com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private UUID id;
    private UUID userId;
    private String payerEmail;
    private UUID referenceId;
    private String referenceType;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private UUID checkoutSessionId;
    private String kernelOrderId;
    private String provider;
    private String method;
    private String providerReference;
    private String checkoutUrl;
    private String redirectUrl;
    private String phoneNumber;
    private String tenantId;
    private UUID invoiceId;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
