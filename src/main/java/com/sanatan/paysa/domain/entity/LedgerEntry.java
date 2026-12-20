package com.sanatan.paysa.domain.entity;

import com.sanatan.paysa.domain.enums.Currency;
import com.sanatan.paysa.domain.enums.EntryDirection;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Append-only immutable double-entry ledger row.
 * All columns are updatable = false to preserve financial auditability.
 */
@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {

    @Id
    @Column(updatable = false)
    private UUID id;

    @Column(name = "transaction_ref", nullable = false, updatable = false, length = 120)
    private String transactionRef;

    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 10)
    private EntryDirection direction;

    @Column(nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 3)
    private Currency currency;

    @Column(name = "entry_type", nullable = false, updatable = false, length = 50)
    private String entryType;

    @Column(updatable = false, length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LedgerEntry() {}

    public LedgerEntry(String transactionRef, UUID accountId, EntryDirection direction,
                       BigDecimal amount, String entryType, String description) {
        this.id = UUID.randomUUID();
        this.transactionRef = transactionRef;
        this.accountId = accountId;
        this.direction = direction;
        this.amount = amount;
        this.currency = Currency.INR;
        this.entryType = entryType;
        this.description = description;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getTransactionRef() { return transactionRef; }
    public UUID getAccountId() { return accountId; }
    public EntryDirection getDirection() { return direction; }
    public BigDecimal getAmount() { return amount; }
    public Currency getCurrency() { return currency; }
    public String getEntryType() { return entryType; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
}
