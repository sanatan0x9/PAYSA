package com.sanatan.paysa.service;

import com.sanatan.paysa.domain.enums.PaymentMethod;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Simulated Indian PSP (UPI/Card/NetBanking) gateway adapter guarded by
 * Resilience4j exponential-backoff Retry and CircuitBreaker.
 */
@Component
public class PaymentProviderClient {

    @Retry(name = "paymentProvider")
    @CircuitBreaker(name = "paymentProvider", fallbackMethod = "authorizeFallback")
    public String authorize(UUID paymentId, PaymentMethod method, BigDecimal amount) {
        return "PSP-" + method.name() + "-" + paymentId.toString().substring(0, 8).toUpperCase();
    }

    @SuppressWarnings("unused")
    private String authorizeFallback(UUID paymentId, PaymentMethod method, BigDecimal amount, Throwable ex) {
        throw new IllegalStateException("External payment provider temporarily unavailable: " + ex.getMessage(), ex);
    }
}
