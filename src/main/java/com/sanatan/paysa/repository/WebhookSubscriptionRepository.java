package com.sanatan.paysa.repository;

import com.sanatan.paysa.domain.entity.WebhookSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WebhookSubscriptionRepository extends JpaRepository<WebhookSubscription, UUID> {
    List<WebhookSubscription> findByMerchantIdAndActiveTrue(UUID merchantId);
}
