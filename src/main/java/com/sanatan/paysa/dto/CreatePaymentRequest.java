package com.sanatan.paysa.dto;

import com.sanatan.paysa.domain.enums.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreatePaymentRequest(
        @NotNull UUID walletId,
        @NotNull UUID merchantId,
        @NotNull @DecimalMin("1.00") BigDecimal amount,
        @NotNull PaymentMethod method,
        @Size(max = 255) String description
) {}
