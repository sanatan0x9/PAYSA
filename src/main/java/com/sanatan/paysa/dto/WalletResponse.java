package com.sanatan.paysa.dto;

import com.sanatan.paysa.domain.entity.Wallet;
import com.sanatan.paysa.domain.enums.Currency;
import com.sanatan.paysa.domain.enums.WalletStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WalletResponse(
        UUID id,
        String ownerId,
        String ownerName,
        Currency currency,
        BigDecimal balance,
        WalletStatus status,
        Instant updatedAt
) {
    public static WalletResponse from(Wallet w) {
        return new WalletResponse(
                w.getId(),
                w.getOwnerId(),
                w.getOwnerName(),
                w.getCurrency(),
                w.getBalance(),
                w.getStatus(),
                w.getUpdatedAt()
        );
    }
}
