package com.sanatan.paysa.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record WalletTopUpRequest(
        @NotNull @DecimalMin("1.00") BigDecimal amount,
        @Size(max = 120) String reference
) {}
