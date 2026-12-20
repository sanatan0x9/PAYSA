package com.sanatan.paysa.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Atomic Redis token-bucket rate limiter implemented with a Lua script.
 */
@Service
public class RateLimiterService {

    private static final Logger log = LoggerFactory.getLogger(RateLimiterService.class);

    private static final String TOKEN_BUCKET_LUA = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refill_rate = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            local requested = tonumber(ARGV[4])

            local data = redis.call('HMGET', key, 'tokens', 'ts')
            local tokens = tonumber(data[1])
            local last_ts = tonumber(data[2])

            if tokens == nil then
              tokens = capacity
              last_ts = now
            end

            local elapsed = math.max(0, now - last_ts)
            tokens = math.min(capacity, tokens + (elapsed * refill_rate))

            local allowed = 0
            if tokens >= requested then
              tokens = tokens - requested
              allowed = 1
            end

            redis.call('HMSET', key, 'tokens', tokens, 'ts', now)
            redis.call('EXPIRE', key, math.ceil(capacity / math.max(refill_rate, 1)) * 2)
            return {allowed, math.floor(tokens)}
            """;

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List> script;
    private final int capacity;
    private final int refillPerSecond;

    public RateLimiterService(
            StringRedisTemplate redisTemplate,
            @Value("${paysa.rate-limit.capacity:100}") int capacity,
            @Value("${paysa.rate-limit.refill-per-second:50}") int refillPerSecond) {
        this.redisTemplate = redisTemplate;
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.script = new DefaultRedisScript<>(TOKEN_BUCKET_LUA, List.class);
    }

    public RateLimitDecision tryAcquire(String clientId) {
        try {
            String key = "paysa:rl:" + clientId;
            List<?> result = redisTemplate.execute(
                    script,
                    List.of(key),
                    String.valueOf(capacity),
                    String.valueOf(refillPerSecond),
                    String.valueOf(Instant.now().getEpochSecond()),
                    "1"
            );
            if (result != null && result.size() >= 2) {
                long allowed = ((Number) result.get(0)).longValue();
                long remaining = ((Number) result.get(1)).longValue();
                return new RateLimitDecision(allowed == 1L, remaining);
            }
        } catch (Exception ex) {
            log.warn("Redis rate limiter unavailable, failing open: {}", ex.getMessage());
        }
        return new RateLimitDecision(true, capacity);
    }

    public record RateLimitDecision(boolean allowed, long remainingTokens) {}
}
