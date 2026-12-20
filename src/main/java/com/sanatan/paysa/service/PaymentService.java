package com.sanatan.paysa.service;

import com.sanatan.paysa.common.ApiError;
import com.sanatan.paysa.common.Result;
import com.sanatan.paysa.domain.entity.Merchant;
import com.sanatan.paysa.domain.entity.Payment;
import com.sanatan.paysa.domain.entity.Wallet;
import com.sanatan.paysa.dto.CreatePaymentRequest;
import com.sanatan.paysa.dto.PaymentResponse;
import com.sanatan.paysa.kafka.PaymentEvent;
import com.sanatan.paysa.kafka.PaymentEventProducer;
import com.sanatan.paysa.repository.MerchantRepository;
import com.sanatan.paysa.repository.PaymentRepository;
import com.sanatan.paysa.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final WalletRepository walletRepository;
    private final MerchantRepository merchantRepository;
    private final LedgerService ledgerService;
    private final IdempotencyService idempotencyService;
    private final PaymentProviderClient providerClient;
    private final AuditService auditService;
    private final PaymentEventProducer eventProducer;
    private final WalletService walletService;

    public PaymentService(
            PaymentRepository paymentRepository,
            WalletRepository walletRepository,
            MerchantRepository merchantRepository,
            LedgerService ledgerService,
            IdempotencyService idempotencyService,
            PaymentProviderClient providerClient,
            AuditService auditService,
            PaymentEventProducer eventProducer,
            WalletService walletService) {
        this.paymentRepository = paymentRepository;
        this.walletRepository = walletRepository;
        this.merchantRepository = merchantRepository;
        this.ledgerService = ledgerService;
        this.idempotencyService = idempotencyService;
        this.providerClient = providerClient;
        this.auditService = auditService;
        this.eventProducer = eventProducer;
        this.walletService = walletService;
    }

    @Transactional
    public Result<PaymentResponse, ApiError> processPayment(CreatePaymentRequest request, String idempotencyKey) {
        Optional<Result<PaymentResponse, ApiError>> existing =
                idempotencyService.checkExisting(idempotencyKey, request, PaymentResponse.class);
        if (existing.isPresent()) {
            return existing.get();
        }

        Optional<Merchant> merchantOpt = merchantRepository.findById(request.merchantId());
        if (merchantOpt.isEmpty() || !merchantOpt.get().isActive()) {
            return Result.err(ApiError.notFound("Active merchant not found: " + request.merchantId()));
        }
        Merchant merchant = merchantOpt.get();

        if (request.walletId().equals(merchant.getSettlementWalletId())) {
            return Result.err(ApiError.badRequest("Cannot pay merchant's own settlement wallet"));
        }

        // Deterministic UUID lock ordering eliminates deadlocks under concurrent transfers.
        List<UUID> orderedIds = Arrays.asList(request.walletId(), merchant.getSettlementWalletId());
        Collections.sort(orderedIds);
        Map<UUID, Wallet> lockedWallets = new HashMap<>();
        for (UUID id : orderedIds) {
            Optional<Wallet> w = walletRepository.findByIdForUpdate(id);
            if (w.isEmpty()) {
                return Result.err(ApiError.notFound("Wallet not found: " + id));
            }
            lockedWallets.put(id, w.get());
        }

        Wallet customerWallet = lockedWallets.get(request.walletId());
        Wallet merchantWallet = lockedWallets.get(merchant.getSettlementWalletId());

        if (customerWallet.getBalance().compareTo(request.amount()) < 0) {
            return Result.err(ApiError.unprocessable("Insufficient INR wallet balance"));
        }

        Payment payment = new Payment(
                customerWallet.getId(),
                merchant.getId(),
                request.amount(),
                request.method(),
                idempotencyKey,
                request.description()
        );

        try {
            String providerRef = providerClient.authorize(payment.getId(), request.method(), request.amount());
            customerWallet.debit(request.amount());
            merchantWallet.credit(request.amount());
            walletRepository.saveAll(List.of(customerWallet, merchantWallet));

            payment.markSucceeded(providerRef);
            paymentRepository.save(payment);

            ledgerService.postDoubleEntry(
                    "PAY-" + payment.getId(),
                    customerWallet.getId(),
                    merchantWallet.getId(),
                    request.amount(),
                    "PAYMENT",
                    "Payment to merchant " + merchant.getMerchantCode()
            );

            auditService.record("PAYMENT_SUCCEEDED", customerWallet.getOwnerId(), "PAYMENT",
                    payment.getId().toString(), "Amount=" + request.amount() + " INR ref=" + providerRef);

            walletService.evictCache(customerWallet.getId());
            walletService.evictCache(merchantWallet.getId());

            PaymentResponse response = PaymentResponse.from(payment);
            idempotencyService.saveRecord(idempotencyKey, request, 201, response);

            eventProducer.publish(PaymentEvent.of(
                    "PAYMENT_SUCCEEDED", payment.getId(), merchant.getId(),
                    customerWallet.getId(), request.amount(), "SUCCEEDED"));

            return Result.ok(response);
        } catch (RuntimeException ex) {
            payment.markFailed(ex.getMessage());
            paymentRepository.save(payment);
            auditService.record("PAYMENT_FAILED", customerWallet.getOwnerId(), "PAYMENT",
                    payment.getId().toString(), ex.getMessage());
            eventProducer.publish(PaymentEvent.of(
                    "PAYMENT_FAILED", payment.getId(), merchant.getId(),
                    customerWallet.getId(), request.amount(), "FAILED"));
            return Result.err(ApiError.serviceUnavailable("Payment authorization failed: " + ex.getMessage()));
        }
    }

    @Transactional(readOnly = true)
    public Result<PaymentResponse, ApiError> getPayment(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .map(p -> Result.<PaymentResponse, ApiError>ok(PaymentResponse.from(p)))
                .orElseGet(() -> Result.err(ApiError.notFound("Payment not found: " + paymentId)));
    }
}
