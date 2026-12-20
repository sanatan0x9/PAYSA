package com.sanatan.paysa.kafka;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentEvent(
        String eventId,
        String eventType,
        UUID paymentId,
        UUID merchantId,
        UUID walletId,
        BigDecimal amount,
        String currency,
        String status,
        Instant occurredAt
) {
    public static PaymentEvent of(String eventType, UUID paymentId, UUID merchantId,
                                  UUID walletId, BigDecimal amount, String status) {
        return new PaymentEvent(
                UUID.randomUUID().toString(),
                eventType,
                paymentId,
                merchantId,
                walletId,
                amount,
                "INR",
                status,
                Instant.now()
        );
    }
}
