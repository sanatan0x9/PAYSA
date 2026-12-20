package com.sanatan.paysa.dto;

import com.sanatan.paysa.domain.entity.Refund;
import com.sanatan.paysa.domain.enums.Currency;
import com.sanatan.paysa.domain.enums.RefundStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RefundResponse(
        UUID id,
        UUID paymentId,
        BigDecimal amount,
        Currency currency,
        RefundStatus status,
        String reason,
        String idempotencyKey,
        Instant createdAt
) {
    public static RefundResponse from(Refund r) {
        return new RefundResponse(
                r.getId(),
                r.getPaymentId(),
                r.getAmount(),
                r.getCurrency(),
                r.getStatus(),
                r.getReason(),
                r.getIdempotencyKey(),
                r.getCreatedAt()
        );
    }
}
