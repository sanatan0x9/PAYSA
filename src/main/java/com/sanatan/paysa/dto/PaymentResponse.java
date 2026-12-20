package com.sanatan.paysa.dto;

import com.sanatan.paysa.domain.entity.Payment;
import com.sanatan.paysa.domain.enums.Currency;
import com.sanatan.paysa.domain.enums.PaymentMethod;
import com.sanatan.paysa.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID walletId,
        UUID merchantId,
        BigDecimal amount,
        BigDecimal refundedAmount,
        Currency currency,
        PaymentMethod method,
        PaymentStatus status,
        String providerReference,
        String idempotencyKey,
        String description,
        String failureReason,
        Instant createdAt
) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(
                p.getId(),
                p.getWalletId(),
                p.getMerchantId(),
                p.getAmount(),
                p.getRefundedAmount(),
                p.getCurrency(),
                p.getMethod(),
                p.getStatus(),
                p.getProviderReference(),
                p.getIdempotencyKey(),
                p.getDescription(),
                p.getFailureReason(),
                p.getCreatedAt()
        );
    }
}
