package com.sanatan.paysa.controller;

import com.sanatan.paysa.common.ApiResponse;
import com.sanatan.paysa.dto.LedgerEntryResponse;
import com.sanatan.paysa.service.LedgerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger")
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @GetMapping("/transactions/{txRef}")
    public ResponseEntity<ApiResponse<List<LedgerEntryResponse>>> byTransaction(@PathVariable String txRef) {
        List<LedgerEntryResponse> entries = ledgerService.getByTransactionRef(txRef).stream()
                .map(LedgerEntryResponse::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(entries));
    }

    @GetMapping("/accounts/{accountId}")
    public ResponseEntity<ApiResponse<List<LedgerEntryResponse>>> byAccount(@PathVariable UUID accountId) {
        List<LedgerEntryResponse> entries = ledgerService.getByAccountId(accountId).stream()
                .map(LedgerEntryResponse::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(entries));
    }
}
