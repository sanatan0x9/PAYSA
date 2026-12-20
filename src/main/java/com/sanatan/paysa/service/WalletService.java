package com.sanatan.paysa.service;

import com.sanatan.paysa.common.ApiError;
import com.sanatan.paysa.common.Result;
import com.sanatan.paysa.domain.entity.Wallet;
import com.sanatan.paysa.dto.CreateWalletRequest;
import com.sanatan.paysa.dto.WalletResponse;
import com.sanatan.paysa.dto.WalletTopUpRequest;
import com.sanatan.paysa.kafka.PaymentEvent;
import com.sanatan.paysa.kafka.PaymentEventProducer;
import com.sanatan.paysa.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
public class WalletService {

    private static final Logger log = LoggerFactory.getLogger(WalletService.class);
    private static final String CACHE_PREFIX = "paysa:wallet:";

    private final WalletRepository walletRepository;
    private final LedgerService ledgerService;
    private final IdempotencyService idempotencyService;
    private final AuditService auditService;
    private final PaymentEventProducer eventProducer;
    private final RedisTemplate<String, Object> redisTemplate;
    private final Duration cacheTtl;

    public WalletService(
            WalletRepository walletRepository,
            LedgerService ledgerService,
            IdempotencyService idempotencyService,
            AuditService auditService,
            PaymentEventProducer eventProducer,
            RedisTemplate<String, Object> redisTemplate,
            @Value("${paysa.cache.wallet-ttl-seconds:60}") long ttlSeconds) {
        this.walletRepository = walletRepository;
        this.ledgerService = ledgerService;
        this.idempotencyService = idempotencyService;
        this.auditService = auditService;
        this.eventProducer = eventProducer;
        this.redisTemplate = redisTemplate;
        this.cacheTtl = Duration.ofSeconds(ttlSeconds);
    }

    @Transactional
    public Result<WalletResponse, ApiError> createWallet(CreateWalletRequest request) {
        Wallet wallet = walletRepository.save(new Wallet(request.ownerId(), request.ownerName()));
        auditService.record("WALLET_CREATED", request.ownerId(), "WALLET", wallet.getId().toString(),
                "Created INR wallet");
        WalletResponse response = WalletResponse.from(wallet);
        cacheWallet(response);
        return Result.ok(response);
    }

    @Transactional(readOnly = true)
    public Result<WalletResponse, ApiError> getWallet(UUID walletId) {
        try {
            Object cached = redisTemplate.opsForValue().get(CACHE_PREFIX + walletId);
            if (cached instanceof WalletResponse wr) {
                return Result.ok(wr);
            }
        } catch (Exception ex) {
            log.debug("Redis cache read skipped: {}", ex.getMessage());
        }

        return walletRepository.findById(walletId)
                .map(WalletResponse::from)
                .map(resp -> {
                    cacheWallet(resp);
                    return Result.<WalletResponse, ApiError>ok(resp);
                })
                .orElseGet(() -> Result.err(ApiError.notFound("Wallet not found: " + walletId)));
    }

    @Transactional
    public Result<WalletResponse, ApiError> topUp(UUID walletId, WalletTopUpRequest request, String idempotencyKey) {
        Optional<Result<WalletResponse, ApiError>> cached =
                idempotencyService.checkExisting(idempotencyKey, request, WalletResponse.class);
        if (cached.isPresent()) {
            return cached.get();
        }

        Optional<Wallet> walletOpt = walletRepository.findByIdForUpdate(walletId);
        if (walletOpt.isEmpty()) {
            return Result.err(ApiError.notFound("Wallet not found: " + walletId));
        }

        Wallet wallet = walletOpt.get();
        wallet.credit(request.amount());
        walletRepository.save(wallet);

        String txRef = "TOPUP-" + idempotencyKey;
        ledgerService.postDoubleEntry(
                txRef,
                LedgerService.PLATFORM_CLEARING_ACCOUNT,
                wallet.getId(),
                request.amount(),
                "WALLET_TOPUP",
                request.reference() != null ? request.reference() : "INR wallet top-up"
        );

        auditService.record("WALLET_CREDITED", wallet.getOwnerId(), "WALLET", wallet.getId().toString(),
                "Credited " + request.amount() + " INR via " + txRef);

        WalletResponse response = WalletResponse.from(wallet);
        idempotencyService.saveRecord(idempotencyKey, request, 200, response);
        evictCache(wallet.getId());

        eventProducer.publish(PaymentEvent.of(
                "WALLET_CREDITED", null, null, wallet.getId(), request.amount(), "SUCCEEDED"));

        return Result.ok(response);
    }

    public void evictCache(UUID walletId) {
        try {
            redisTemplate.delete(CACHE_PREFIX + walletId);
        } catch (Exception ex) {
            log.debug("Redis cache eviction skipped: {}", ex.getMessage());
        }
    }

    private void cacheWallet(WalletResponse response) {
        try {
            redisTemplate.opsForValue().set(CACHE_PREFIX + response.id(), response, cacheTtl);
        } catch (Exception ex) {
            log.debug("Redis cache write skipped: {}", ex.getMessage());
        }
    }
}
