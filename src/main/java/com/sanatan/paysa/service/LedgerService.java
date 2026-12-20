package com.sanatan.paysa.service;

import com.sanatan.paysa.domain.entity.LedgerEntry;
import com.sanatan.paysa.domain.enums.EntryDirection;
import com.sanatan.paysa.repository.LedgerEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Immutable double-entry ledger service enforcing zero-sum postings
 * (total debits == total credits) within every transaction.
 */
@Service
public class LedgerService {

    public static final UUID PLATFORM_CLEARING_ACCOUNT =
            UUID.fromString("00000000-0000-0000-0000-000000000000");

    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerService(LedgerEntryRepository ledgerEntryRepository) {
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional
    public List<LedgerEntry> postDoubleEntry(
            String transactionRef,
            UUID debitAccountId,
            UUID creditAccountId,
            BigDecimal amount,
            String entryType,
            String description) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Ledger amount must be strictly positive");
        }
        if (debitAccountId.equals(creditAccountId)) {
            throw new IllegalArgumentException("Debit and credit accounts must differ");
        }

        LedgerEntry debit = new LedgerEntry(
                transactionRef, debitAccountId, EntryDirection.DEBIT, amount, entryType, description);
        LedgerEntry credit = new LedgerEntry(
                transactionRef, creditAccountId, EntryDirection.CREDIT, amount, entryType, description);

        assertBalanced(List.of(debit, credit));
        return ledgerEntryRepository.saveAll(List.of(debit, credit));
    }

    public List<LedgerEntry> getByTransactionRef(String transactionRef) {
        return ledgerEntryRepository.findByTransactionRefOrderByCreatedAtAsc(transactionRef);
    }

    public List<LedgerEntry> getByAccountId(UUID accountId) {
        return ledgerEntryRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
    }

    public void assertBalanced(List<LedgerEntry> entries) {
        BigDecimal debits = entries.stream()
                .filter(e -> e.getDirection() == EntryDirection.DEBIT)
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal credits = entries.stream()
                .filter(e -> e.getDirection() == EntryDirection.CREDIT)
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (debits.compareTo(credits) != 0) {
            throw new IllegalStateException(
                    "Unbalanced double-entry posting: debits=" + debits + " credits=" + credits);
        }
    }
}
