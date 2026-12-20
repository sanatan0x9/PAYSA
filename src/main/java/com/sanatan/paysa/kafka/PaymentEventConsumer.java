package com.sanatan.paysa.kafka;

import com.sanatan.paysa.service.WebhookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);

    private final WebhookService webhookService;

    public PaymentEventConsumer(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @KafkaListener(
            topics = "${paysa.kafka.payment-events-topic:paysa.payment.events}",
            groupId = "${spring.kafka.consumer.group-id:paysa-webhook-group}"
    )
    public void onPaymentEvent(PaymentEvent event) {
        log.info("Consumed event {} type={} paymentId={}",
                event.eventId(), event.eventType(), event.paymentId());
        if (event.merchantId() != null) {
            webhookService.dispatchEvent(event);
        }
    }
}
