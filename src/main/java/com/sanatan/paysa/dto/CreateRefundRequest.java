package com.sanatan.paysa.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateRefundRequest(
        @NotNull UUID paymentId,
        @NotNull @DecimalMin("1.00") BigDecimal amount,
        @Size(max = 255) String reason
) {}
