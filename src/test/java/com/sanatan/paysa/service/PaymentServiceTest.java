package com.sanatan.paysa.service;

import com.sanatan.paysa.common.ApiError;
import com.sanatan.paysa.common.Result;
import com.sanatan.paysa.domain.entity.Merchant;
import com.sanatan.paysa.domain.entity.Payment;
import com.sanatan.paysa.domain.entity.Wallet;
import com.sanatan.paysa.domain.enums.PaymentMethod;
import com.sanatan.paysa.dto.CreatePaymentRequest;
import com.sanatan.paysa.dto.PaymentResponse;
import com.sanatan.paysa.kafka.PaymentEventProducer;
import com.sanatan.paysa.repository.MerchantRepository;
import com.sanatan.paysa.repository.PaymentRepository;
import com.sanatan.paysa.repository.WalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private WalletRepository walletRepository;
    @Mock private MerchantRepository merchantRepository;
    @Mock private LedgerService ledgerService;
    @Mock private IdempotencyService idempotencyService;
    @Mock private PaymentProviderClient providerClient;
    @Mock private AuditService auditService;
    @Mock private PaymentEventProducer eventProducer;
    @Mock private WalletService walletService;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void processesPaymentAndUpdatesBalances() {
        Wallet customer = new Wallet("cust-1", "Aarav");
        customer.credit(new BigDecimal("2000.00"));
        Wallet merchantWallet = new Wallet("MRC-1", "Acme Settlement");
        Merchant merchant = new Merchant("MRC-1", "Acme", merchantWallet.getId());

        CreatePaymentRequest req = new CreatePaymentRequest(
                customer.getId(), merchant.getId(), new BigDecimal("750.00"), PaymentMethod.WALLET, "Order #1");

        when(idempotencyService.checkExisting("idem-1", req, PaymentResponse.class))
                .thenReturn(Optional.empty());
        when(merchantRepository.findById(merchant.getId())).thenReturn(Optional.of(merchant));
        when(walletRepository.findByIdForUpdate(customer.getId())).thenReturn(Optional.of(customer));
        when(walletRepository.findByIdForUpdate(merchantWallet.getId())).thenReturn(Optional.of(merchantWallet));
        when(providerClient.authorize(any(UUID.class), eq(PaymentMethod.WALLET), eq(req.amount())))
                .thenReturn("PSP-WALLET-OK");
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Result<PaymentResponse, ApiError> result = paymentService.processPayment(req, "idem-1");

        assertTrue(result.isSuccess());
        assertEquals(new BigDecimal("1250.00"), customer.getBalance());
        assertEquals(new BigDecimal("750.00"), merchantWallet.getBalance());
        verify(ledgerService).postDoubleEntry(
                startsWith("PAY-"), eq(customer.getId()), eq(merchantWallet.getId()),
                eq(req.amount()), eq("PAYMENT"), anyString());
        verify(eventProducer).publish(any());
    }

    @Test
    void rejectsInsufficientBalance() {
        Wallet customer = new Wallet("cust-2", "Meera");
        customer.credit(new BigDecimal("100.00"));
        Wallet merchantWallet = new Wallet("MRC-2", "Beta Settlement");
        Merchant merchant = new Merchant("MRC-2", "Beta", merchantWallet.getId());

        CreatePaymentRequest req = new CreatePaymentRequest(
                customer.getId(), merchant.getId(), new BigDecimal("500.00"), PaymentMethod.UPI, "Order #2");

        when(idempotencyService.checkExisting("idem-2", req, PaymentResponse.class))
                .thenReturn(Optional.empty());
        when(merchantRepository.findById(merchant.getId())).thenReturn(Optional.of(merchant));
        when(walletRepository.findByIdForUpdate(customer.getId())).thenReturn(Optional.of(customer));
        when(walletRepository.findByIdForUpdate(merchantWallet.getId())).thenReturn(Optional.of(merchantWallet));

        Result<PaymentResponse, ApiError> result = paymentService.processPayment(req, "idem-2");

        assertTrue(result.isFailure());
        assertEquals("UNPROCESSABLE_ENTITY", result.getErrorOrThrow().code());
        verifyNoInteractions(ledgerService, eventProducer);
    }
}
