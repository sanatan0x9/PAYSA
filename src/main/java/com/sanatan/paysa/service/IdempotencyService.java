package com.sanatan.paysa.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sanatan.paysa.common.ApiError;
import com.sanatan.paysa.common.Result;
import com.sanatan.paysa.domain.entity.IdempotencyRecord;
import com.sanatan.paysa.repository.IdempotencyRecordRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class IdempotencyService {

    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyService(IdempotencyRecordRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public <T> Optional<Result<T, ApiError>> checkExisting(String key, Object requestPayload, Class<T> responseType) {
        Optional<IdempotencyRecord> existing = repository.findById(key);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        IdempotencyRecord record = existing.get();
        String incomingHash = hashPayload(requestPayload);
        if (!record.getRequestHash().equals(incomingHash)) {
            return Optional.of(Result.err(ApiError.conflict(
                    "Idempotency-Key already used with a different request payload")));
        }
        try {
            T body = objectMapper.readValue(record.getResponseBody(), responseType);
            return Optional.of(Result.ok(body));
        } catch (JsonProcessingException e) {
            return Optional.of(Result.err(ApiError.conflict("Stored idempotent response could not be deserialized")));
        }
    }

    public void saveRecord(String key, Object requestPayload, int status, Object responseBody) {
        try {
            String json = objectMapper.writeValueAsString(responseBody);
            repository.save(new IdempotencyRecord(key, hashPayload(requestPayload), status, json));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize idempotent response", e);
        }
    }

    public String hashPayload(Object payload) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(payload);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(json);
            return HexFormat.of().formatHex(digest);
        } catch (JsonProcessingException | NoSuchAlgorithmException e) {
            String fallback = String.valueOf(payload);
            return Integer.toHexString(fallback.getBytes(StandardCharsets.UTF_8).length);
        }
    }
}
