package com.sanatan.paysa.dto;

import com.sanatan.paysa.domain.entity.Merchant;

import java.time.Instant;
import java.util.UUID;

public record MerchantResponse(
        UUID id,
        String merchantCode,
        String businessName,
        UUID settlementWalletId,
        boolean active,
        Instant createdAt
) {
    public static MerchantResponse from(Merchant m) {
        return new MerchantResponse(
                m.getId(),
                m.getMerchantCode(),
                m.getBusinessName(),
                m.getSettlementWalletId(),
                m.isActive(),
                m.getCreatedAt()
        );
    }
}
