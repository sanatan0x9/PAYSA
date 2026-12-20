package com.sanatan.paysa.dto;

import com.sanatan.paysa.domain.entity.LedgerEntry;
import com.sanatan.paysa.domain.enums.Currency;
import com.sanatan.paysa.domain.enums.EntryDirection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID id,
        String transactionRef,
        UUID accountId,
        EntryDirection direction,
        BigDecimal amount,
        Currency currency,
        String entryType,
        String description,
        Instant createdAt
) {
    public static LedgerEntryResponse from(LedgerEntry e) {
        return new LedgerEntryResponse(
                e.getId(),
                e.getTransactionRef(),
                e.getAccountId(),
                e.getDirection(),
                e.getAmount(),
                e.getCurrency(),
                e.getEntryType(),
                e.getDescription(),
                e.getCreatedAt()
        );
    }
}
