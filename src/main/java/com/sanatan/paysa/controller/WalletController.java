package com.sanatan.paysa.controller;

import com.sanatan.paysa.common.ApiResponse;
import com.sanatan.paysa.dto.CreateWalletRequest;
import com.sanatan.paysa.dto.WalletResponse;
import com.sanatan.paysa.dto.WalletTopUpRequest;
import com.sanatan.paysa.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WalletResponse>> create(@Valid @RequestBody CreateWalletRequest request) {
        return walletService.createWallet(request).fold(
                ok -> ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(ok)),
                err -> ResponseEntity.status(err.status()).body(ApiResponse.failure(err))
        );
    }

    @GetMapping("/{walletId}")
    public ResponseEntity<ApiResponse<WalletResponse>> get(@PathVariable UUID walletId) {
        return walletService.getWallet(walletId).fold(
                ok -> ResponseEntity.ok(ApiResponse.success(ok)),
                err -> ResponseEntity.status(err.status()).body(ApiResponse.failure(err))
        );
    }

    @PostMapping("/{walletId}/topups")
    public ResponseEntity<ApiResponse<WalletResponse>> topUp(
            @PathVariable UUID walletId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody WalletTopUpRequest request) {
        return walletService.topUp(walletId, request, idempotencyKey).fold(
                ok -> ResponseEntity.ok(ApiResponse.success(ok)),
                err -> ResponseEntity.status(err.status()).body(ApiResponse.failure(err))
        );
    }
}
