package com.sanatan.paysa.domain.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "merchants")
public class Merchant {

    @Id
    private UUID id;

    @Column(name = "merchant_code", nullable = false, unique = true, length = 64)
    private String merchantCode;

    @Column(name = "business_name", nullable = false, length = 200)
    private String businessName;

    @Column(name = "settlement_wallet_id", nullable = false)
    private UUID settlementWalletId;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Merchant() {}

    public Merchant(String merchantCode, String businessName, UUID settlementWalletId) {
        this.id = UUID.randomUUID();
        this.merchantCode = merchantCode;
        this.businessName = businessName;
        this.settlementWalletId = settlementWalletId;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getMerchantCode() { return merchantCode; }
    public String getBusinessName() { return businessName; }
    public UUID getSettlementWalletId() { return settlementWalletId; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
