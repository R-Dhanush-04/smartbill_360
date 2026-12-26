
package com.smartbill_backend.service;

import com.smartbill_backend.dto.PurchasePaymentRequest;
import com.smartbill_backend.dto.PurchasePaymentResponse;
import com.smartbill_backend.entity.Purchase;
import com.smartbill_backend.entity.PurchasePayment;
import com.smartbill_backend.entity.PurchaseStatus;
import com.smartbill_backend.repository.PurchasePaymentRepository;
import com.smartbill_backend.repository.PurchaseRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class PurchasePaymentService {

    private final PurchaseRepository purchaseRepository;
    private final PurchasePaymentRepository paymentRepository;
    private final CurrentBusiness currentBusiness;
    private final SupplierLedgerService supplierLedgerService;

    public PurchasePaymentService(
            PurchaseRepository purchaseRepository,
            PurchasePaymentRepository paymentRepository,
            CurrentBusiness currentBusiness,
            SupplierLedgerService supplierLedgerService
    ) {
        this.purchaseRepository = purchaseRepository;
        this.paymentRepository = paymentRepository;
        this.currentBusiness = currentBusiness;
        this.supplierLedgerService = supplierLedgerService;
    }

    // ADD PAYMENT
    @Transactional
    public PurchasePaymentResponse addPayment(
            Long purchaseId,
            PurchasePaymentRequest request
    ) {
        Long businessId = getCurrentBusinessId();

        validatePurchaseId(purchaseId);

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment details are required"
            );
        }

        // Lock purchase to prevent concurrent overpayments
        Purchase purchase = purchaseRepository
                .findByIdAndBusinessIdForUpdate(purchaseId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Purchase not found"
                ));

        if (purchase.getStatus() != PurchaseStatus.RECEIVED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment is allowed only for received purchases"
            );
        }

        // Validate payment amount
        BigDecimal amount = request.getAmount();

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.scale() > 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount must be positive with maximum 2 decimal places"
            );
        }

        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount cannot have more than 2 decimal places"
            );
        }

        // Validate payment method
        String paymentMethod = clean(request.getPaymentMethod());

        if (paymentMethod == null || paymentMethod.length() > 30) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment method is required and must not exceed 30 characters"
            );
        }

        // Validate payment date
        LocalDate paymentDate = request.getPaymentDate() == null
                ? LocalDate.now()
                : request.getPaymentDate();

        if (paymentDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment date cannot be in the future"
            );
        }

        BigDecimal totalAmount = zeroIfNull(purchase.getTotalAmount());
        BigDecimal paidAmount = zeroIfNull(purchase.getPaidAmount());
        BigDecimal returnedAmount = zeroIfNull(purchase.getReturnedAmount());

        // Outstanding = Total - Paid - Returned
        BigDecimal outstanding = totalAmount
                .subtract(paidAmount)
                .subtract(returnedAmount);

        if (outstanding.compareTo(BigDecimal.ZERO) < 0) {
            outstanding = BigDecimal.ZERO;
        }

        if (amount.compareTo(outstanding) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment exceeds outstanding amount: " + outstanding
            );
        }

        // Create payment
        PurchasePayment payment = new PurchasePayment();

        payment.setPurchase(purchase);
        payment.setAmount(amount);
        payment.setPaymentDate(paymentDate);
        payment.setPaymentMethod(paymentMethod);
        payment.setReferenceNumber(clean(request.getReferenceNumber()));
        payment.setNotes(clean(request.getNotes()));

        PurchasePayment savedPayment = paymentRepository.save(payment);

        // Update purchase paid amount
        purchase.setPaidAmount(paidAmount.add(amount));

        purchaseRepository.save(purchase);

        // Record supplier payment as DEBIT in supplier ledger
        supplierLedgerService.recordPayment(savedPayment);

        return PurchasePaymentResponse.from(savedPayment);
    }

    // GET PAYMENT HISTORY
    @Transactional(readOnly = true)
    public List<PurchasePaymentResponse> getPayments(Long purchaseId) {

        Long businessId = getCurrentBusinessId();

        validatePurchaseId(purchaseId);

        // Verify purchase belongs to current business
        purchaseRepository.findByIdAndBusiness_Id(
                        purchaseId,
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Purchase not found"
                ));

        return paymentRepository
                .findByPurchase_IdOrderByPaymentDateDescIdDesc(purchaseId)
                .stream()
                .map(PurchasePaymentResponse::from)
                .toList();
    }

    // VALIDATE PURCHASE ID
    private void validatePurchaseId(Long purchaseId) {

        if (purchaseId == null || purchaseId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid purchase ID"
            );
        }
    }

    // CURRENT BUSINESS
    private Long getCurrentBusinessId() {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Valid business login is required"
            );
        }

        return businessId;
    }

    // NULL AMOUNT HANDLING
    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    // CLEAN OPTIONAL STRINGS
    private String clean(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
