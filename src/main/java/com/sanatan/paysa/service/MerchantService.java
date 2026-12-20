package com.sanatan.paysa.service;

import com.sanatan.paysa.common.ApiError;
import com.sanatan.paysa.common.Result;
import com.sanatan.paysa.domain.entity.Merchant;
import com.sanatan.paysa.domain.entity.Wallet;
import com.sanatan.paysa.dto.CreateMerchantRequest;
import com.sanatan.paysa.dto.MerchantResponse;
import com.sanatan.paysa.repository.MerchantRepository;
import com.sanatan.paysa.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class MerchantService {

    private final MerchantRepository merchantRepository;
    private final WalletRepository walletRepository;
    private final AuditService auditService;

    public MerchantService(MerchantRepository merchantRepository,
                           WalletRepository walletRepository,
                           AuditService auditService) {
        this.merchantRepository = merchantRepository;
        this.walletRepository = walletRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Result<MerchantResponse, ApiError> createMerchant(CreateMerchantRequest request) {
        if (merchantRepository.findByMerchantCode(request.merchantCode()).isPresent()) {
            return Result.err(ApiError.conflict("Merchant code already exists: " + request.merchantCode()));
        }
        Wallet settlementWallet = walletRepository.save(
                new Wallet(request.merchantCode(), request.businessName() + " Settlement"));
        Merchant merchant = merchantRepository.save(
                new Merchant(request.merchantCode(), request.businessName(), settlementWallet.getId()));

        auditService.record("MERCHANT_CREATED", request.merchantCode(), "MERCHANT",
                merchant.getId().toString(), "Onboarded merchant with settlement wallet " + settlementWallet.getId());
        return Result.ok(MerchantResponse.from(merchant));
    }

    @Transactional(readOnly = true)
    public Result<MerchantResponse, ApiError> getMerchant(UUID merchantId) {
        return merchantRepository.findById(merchantId)
                .map(m -> Result.<MerchantResponse, ApiError>ok(MerchantResponse.from(m)))
                .orElseGet(() -> Result.err(ApiError.notFound("Merchant not found: " + merchantId)));
    }
}
