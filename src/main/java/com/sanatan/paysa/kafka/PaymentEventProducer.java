package com.sanatan.paysa.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventProducer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventProducer.class);

    private final KafkaTemplate<String, PaymentEvent> kafkaTemplate;
    private final String topic;

    public PaymentEventProducer(
            KafkaTemplate<String, PaymentEvent> kafkaTemplate,
            @Value("${paysa.kafka.payment-events-topic:paysa.payment.events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publish(PaymentEvent event) {
        String key = event.merchantId() != null ? event.merchantId().toString() : event.eventId();
        kafkaTemplate.send(topic, key, event).whenComplete((res, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event {} to topic {}: {}", event.eventId(), topic, ex.getMessage());
            } else {
                log.debug("Published event {} ({}) to partition {}",
                        event.eventId(), event.eventType(), res.getRecordMetadata().partition());
            }
        });
    }
}
