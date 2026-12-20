package com.sanatan.paysa.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sanatan.paysa.domain.entity.WebhookSubscription;
import com.sanatan.paysa.dto.WebhookSubscriptionRequest;
import com.sanatan.paysa.kafka.PaymentEvent;
import com.sanatan.paysa.repository.WebhookSubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;

@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final WebhookSubscriptionRepository subscriptionRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String webhookSecret;

    public WebhookService(
            WebhookSubscriptionRepository subscriptionRepository,
            RestClient restClient,
            ObjectMapper objectMapper,
            @Value("${paysa.webhook.secret}") String webhookSecret) {
        this.subscriptionRepository = subscriptionRepository;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.webhookSecret = webhookSecret;
    }

    public WebhookSubscription register(WebhookSubscriptionRequest request) {
        return subscriptionRepository.save(
                new WebhookSubscription(request.merchantId(), request.targetUrl()));
    }

    public void dispatchEvent(PaymentEvent event) {
        List<WebhookSubscription> subs = subscriptionRepository
                .findByMerchantIdAndActiveTrue(event.merchantId());
        if (subs.isEmpty()) {
            return;
        }
        try {
            String body = objectMapper.writeValueAsString(event);
            String signature = signHmacSha256(body);

            for (WebhookSubscription sub : subs) {
                try {
                    restClient.post()
                            .uri(sub.getTargetUrl())
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-Paysa-Signature", signature)
                            .header("X-Paysa-Event-Id", event.eventId())
                            .body(body)
                            .retrieve()
                            .toBodilessEntity();
                    log.debug("Delivered webhook {} to {}", event.eventId(), sub.getTargetUrl());
                } catch (Exception ex) {
                    log.warn("Webhook delivery failed for {}: {}", sub.getTargetUrl(), ex.getMessage());
                }
            }
        } catch (Exception ex) {
            log.error("Failed to serialize webhook event {}: {}", event.eventId(), ex.getMessage());
        }
    }

    public String signHmacSha256(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign webhook payload", e);
        }
    }
}
