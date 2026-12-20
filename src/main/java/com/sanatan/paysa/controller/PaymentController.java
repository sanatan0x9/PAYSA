package com.sanatan.paysa.controller;

import com.sanatan.paysa.common.ApiResponse;
import com.sanatan.paysa.dto.CreatePaymentRequest;
import com.sanatan.paysa.dto.PaymentResponse;
import com.sanatan.paysa.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PaymentResponse>> create(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreatePaymentRequest request) {
        return paymentService.processPayment(request, idempotencyKey).fold(
                ok -> ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(ok)),
                err -> ResponseEntity.status(err.status()).body(ApiResponse.failure(err))
        );
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<ApiResponse<PaymentResponse>> get(@PathVariable UUID paymentId) {
        return paymentService.getPayment(paymentId).fold(
                ok -> ResponseEntity.ok(ApiResponse.success(ok)),
                err -> ResponseEntity.status(err.status()).body(ApiResponse.failure(err))
        );
    }
}
