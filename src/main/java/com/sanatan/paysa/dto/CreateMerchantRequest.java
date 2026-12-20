package com.sanatan.paysa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateMerchantRequest(
        @NotBlank @Size(max = 64) String merchantCode,
        @NotBlank @Size(max = 200) String businessName
) {}
