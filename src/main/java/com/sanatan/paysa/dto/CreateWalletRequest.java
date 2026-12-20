package com.sanatan.paysa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWalletRequest(
        @NotBlank @Size(max = 100) String ownerId,
        @NotBlank @Size(max = 150) String ownerName
) {}
