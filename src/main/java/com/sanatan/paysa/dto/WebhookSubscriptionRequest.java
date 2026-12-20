package com.sanatan.paysa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record WebhookSubscriptionRequest(
        @NotNull UUID merchantId,
        @NotBlank @Size(max = 500) String targetUrl
) {}
