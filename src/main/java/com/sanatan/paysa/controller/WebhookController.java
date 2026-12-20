package com.sanatan.paysa.controller;

import com.sanatan.paysa.common.ApiResponse;
import com.sanatan.paysa.domain.entity.WebhookSubscription;
import com.sanatan.paysa.dto.WebhookSubscriptionRequest;
import com.sanatan.paysa.service.WebhookService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WebhookSubscription>> register(
            @Valid @RequestBody WebhookSubscriptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(webhookService.register(request)));
    }
}
