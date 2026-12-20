package com.sanatan.paysa.service;

import com.sanatan.paysa.common.ApiError;
import com.sanatan.paysa.common.Result;
import com.sanatan.paysa.domain.entity.Merchant;
import com.sanatan.paysa.domain.entity.Payment;
import com.sanatan.paysa.domain.entity.Refund;
import com.sanatan.paysa.domain.entity.Wallet;
import com.sanatan.paysa.domain.enums.PaymentStatus;
import com.sanatan.paysa.dto.CreateRefundRequest;
import com.sanatan.paysa.dto.RefundResponse;
import com.sanatan.paysa.kafka.PaymentEvent;
import com.sanatan.paysa.kafka.PaymentEventProducer;
import com.sanatan.paysa.repository.MerchantRepository;
import com.sanatan.paysa.repository.PaymentRepository;
import com.sanatan.paysa.repository.RefundRepository;
import com.sanatan.paysa.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class RefundService {

    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final MerchantRepository merchantRepository;
    private final WalletRepository walletRepository;
    private final LedgerService ledgerService;
    private final IdempotencyService idempotencyService;
    private final AuditService auditService;
    private final PaymentEventProducer eventProducer;
    private final WalletService walletService;

    public RefundService(
            RefundRepository refundRepository,
            PaymentRepository paymentRepository,
            MerchantRepository merchantRepository,
            WalletRepository walletRepository,
            LedgerService ledgerService,
            IdempotencyService idempotencyService,
            AuditService auditService,
            PaymentEventProducer eventProducer,
            WalletService walletService) {
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.merchantRepository = merchantRepository;
        this.walletRepository = walletRepository;
        this.ledgerService = ledgerService;
        this.idempotencyService = idempotencyService;
        this.auditService = auditService;
        this.eventProducer = eventProducer;
        this.walletService = walletService;
    }

    @Transactional
    public Result<RefundResponse, ApiError> processRefund(CreateRefundRequest request, String idempotencyKey) {
        Optional<Result<RefundResponse, ApiError>> existing =
                idempotencyService.checkExisting(idempotencyKey, request, RefundResponse.class);
        if (existing.isPresent()) {
            return existing.get();
        }

        Optional<Payment> paymentOpt = paymentRepository.findByIdForUpdate(request.paymentId());
        if (paymentOpt.isEmpty()) {
            return Result.err(ApiError.notFound("Payment not found: " + request.paymentId()));
        }
        Payment payment = paymentOpt.get();

        if (payment.getStatus() != PaymentStatus.SUCCEEDED
                && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            return Result.err(ApiError.unprocessable("Payment is not eligible for refund: " + payment.getStatus()));
        }

        if (request.amount().compareTo(payment.getRefundableAmount()) > 0) {
            return Result.err(ApiError.unprocessable("Refund exceeds remaining refundable amount"));
        }

        Merchant merchant = merchantRepository.findById(payment.getMerchantId())
                .orElseThrow(() -> new IllegalStateException("Merchant missing for payment " + payment.getId()));

        List<UUID> orderedIds = Arrays.asList(payment.getWalletId(), merchant.getSettlementWalletId());
        Collections.sort(orderedIds);
        Map<UUID, Wallet> locked = new HashMap<>();
        for (UUID id : orderedIds) {
            locked.put(id, walletRepository.findByIdForUpdate(id)
                    .orElseThrow(() -> new IllegalStateException("Wallet missing: " + id)));
        }

        Wallet customerWallet = locked.get(payment.getWalletId());
        Wallet merchantWallet = locked.get(merchant.getSettlementWalletId());

        if (merchantWallet.getBalance().compareTo(request.amount()) < 0) {
            return Result.err(ApiError.unprocessable("Merchant settlement wallet has insufficient INR balance"));
        }

        merchantWallet.debit(request.amount());
        customerWallet.credit(request.amount());
        walletRepository.saveAll(List.of(merchantWallet, customerWallet));

        payment.recordRefund(request.amount());
        paymentRepository.save(payment);

        Refund refund = refundRepository.save(
                new Refund(payment.getId(), request.amount(), request.reason(), idempotencyKey));

        ledgerService.postDoubleEntry(
                "REF-" + refund.getId(),
                merchantWallet.getId(),
                customerWallet.getId(),
                request.amount(),
                "REFUND",
                request.reason() != null ? request.reason() : "Payment refund"
        );

        auditService.record("REFUND_SUCCEEDED", merchant.getMerchantCode(), "REFUND",
                refund.getId().toString(), "Refunded " + request.amount() + " INR for payment " + payment.getId());

        walletService.evictCache(customerWallet.getId());
        walletService.evictCache(merchantWallet.getId());

        RefundResponse response = RefundResponse.from(refund);
        idempotencyService.saveRecord(idempotencyKey, request, 201, response);

        eventProducer.publish(PaymentEvent.of(
                "REFUND_SUCCEEDED", payment.getId(), merchant.getId(),
                customerWallet.getId(), request.amount(), "SUCCEEDED"));

        return Result.ok(response);
    }
}
