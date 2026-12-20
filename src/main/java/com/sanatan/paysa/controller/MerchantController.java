package com.sanatan.paysa.controller;

import com.sanatan.paysa.common.ApiResponse;
import com.sanatan.paysa.dto.CreateMerchantRequest;
import com.sanatan.paysa.dto.MerchantResponse;
import com.sanatan.paysa.service.MerchantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/merchants")
public class MerchantController {

    private final MerchantService merchantService;

    public MerchantController(MerchantService merchantService) {
        this.merchantService = merchantService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MerchantResponse>> create(@Valid @RequestBody CreateMerchantRequest request) {
        return merchantService.createMerchant(request).fold(
                ok -> ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(ok)),
                err -> ResponseEntity.status(err.status()).body(ApiResponse.failure(err))
        );
    }

    @GetMapping("/{merchantId}")
    public ResponseEntity<ApiResponse<MerchantResponse>> get(@PathVariable UUID merchantId) {
        return merchantService.getMerchant(merchantId).fold(
                ok -> ResponseEntity.ok(ApiResponse.success(ok)),
                err -> ResponseEntity.status(err.status()).body(ApiResponse.failure(err))
        );
    }
}
