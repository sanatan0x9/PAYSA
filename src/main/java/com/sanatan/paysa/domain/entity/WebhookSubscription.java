package com.sanatan.paysa.domain.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webhook_subscriptions")
public class WebhookSubscription {

    @Id
    private UUID id;

    @Column(name = "merchant_id", nullable = false)
    private UUID merchantId;

    @Column(name = "target_url", nullable = false, length = 500)
    private String targetUrl;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected WebhookSubscription() {}

    public WebhookSubscription(UUID merchantId, String targetUrl) {
        this.id = UUID.randomUUID();
        this.merchantId = merchantId;
        this.targetUrl = targetUrl;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getMerchantId() { return merchantId; }
    public String getTargetUrl() { return targetUrl; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
