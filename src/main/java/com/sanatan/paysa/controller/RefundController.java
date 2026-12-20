package com.sanatan.paysa.controller;

import com.sanatan.paysa.common.ApiResponse;
import com.sanatan.paysa.dto.CreateRefundRequest;
import com.sanatan.paysa.dto.RefundResponse;
import com.sanatan.paysa.service.RefundService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/refunds")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<RefundResponse>> create(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateRefundRequest request) {
        return refundService.processRefund(request, idempotencyKey).fold(
                ok -> ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(ok)),
                err -> ResponseEntity.status(err.status()).body(ApiResponse.failure(err))
        );
    }
}
