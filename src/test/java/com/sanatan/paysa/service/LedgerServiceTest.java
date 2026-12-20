package com.sanatan.paysa.service;

import com.sanatan.paysa.domain.entity.LedgerEntry;
import com.sanatan.paysa.domain.enums.EntryDirection;
import com.sanatan.paysa.repository.LedgerEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {

    @Mock
    private LedgerEntryRepository repository;

    @InjectMocks
    private LedgerService ledgerService;

    @Test
    void postsBalancedDoubleEntry() {
        UUID debitAcc = UUID.randomUUID();
        UUID creditAcc = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("1500.00");

        when(repository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<LedgerEntry> entries = ledgerService.postDoubleEntry(
                "PAY-1001", debitAcc, creditAcc, amount, "PAYMENT", "Test payment");

        assertEquals(2, entries.size());
        assertEquals(EntryDirection.DEBIT, entries.get(0).getDirection());
        assertEquals(EntryDirection.CREDIT, entries.get(1).getDirection());
        assertEquals(amount, entries.get(0).getAmount());
        assertEquals(amount, entries.get(1).getAmount());
    }

    @Test
    void rejectsSameDebitAndCreditAccount() {
        UUID acc = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () ->
                ledgerService.postDoubleEntry("TX-1", acc, acc, BigDecimal.TEN, "PAYMENT", "Invalid"));
    }

    @Test
    void rejectsUnbalancedEntries() {
        LedgerEntry debit = new LedgerEntry("TX-2", UUID.randomUUID(), EntryDirection.DEBIT,
                new BigDecimal("100.00"), "PAYMENT", "d");
        LedgerEntry credit = new LedgerEntry("TX-2", UUID.randomUUID(), EntryDirection.CREDIT,
                new BigDecimal("99.00"), "PAYMENT", "c");

        assertThrows(IllegalStateException.class, () ->
                ledgerService.assertBalanced(List.of(debit, credit)));
    }
}
