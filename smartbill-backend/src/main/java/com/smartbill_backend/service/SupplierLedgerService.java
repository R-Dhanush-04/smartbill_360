
package com.smartbill_backend.service;

import com.smartbill_backend.dto.SupplierLedgerResponse;
import com.smartbill_backend.entity.*;
import com.smartbill_backend.repository.SupplierLedgerRepository;
import com.smartbill_backend.repository.SupplierRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class SupplierLedgerService {

    private final SupplierLedgerRepository ledgerRepository;
    private final SupplierRepository supplierRepository;

    public SupplierLedgerService(
            SupplierLedgerRepository ledgerRepository,
            SupplierRepository supplierRepository
    ) {
        this.ledgerRepository = ledgerRepository;
        this.supplierRepository = supplierRepository;
    }

    // 1. Record supplier opening balance
    @Transactional
    public void recordOpeningBalance(
            Long businessId,
            Long supplierId
    ) {

        Supplier supplier = getLockedSupplier(businessId, supplierId);

        BigDecimal openingBalance = normalizeAmount(
                supplier.getOpeningBalance()
        );

        if (openingBalance.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        recordTransaction(
                supplier,
                SupplierLedgerType.OPENING_BALANCE,
                "OPENING-" + supplier.getId(),
                BigDecimal.ZERO,
                openingBalance,
                LocalDate.now(),
                "Supplier opening balance"
        );
    }

    // 2. Record purchase
    @Transactional
    public void recordPurchase(Purchase purchase) {

        if (purchase == null || purchase.getId() == null) {
            throw badRequest("Saved purchase is required");
        }

        if (purchase.getBusiness() == null
                || purchase.getSupplier() == null) {
            throw badRequest("Purchase business and supplier are required");
        }

        if (purchase.getStatus() != PurchaseStatus.RECEIVED) {
            throw badRequest("Only received purchases can be recorded");
        }

        Supplier supplier = getLockedSupplier(
                purchase.getBusiness().getId(),
                purchase.getSupplier().getId()
        );

        BigDecimal amount = normalizeAmount(purchase.getTotalAmount());

        validatePositiveAmount(amount, "Purchase amount");

        recordTransaction(
                supplier,
                SupplierLedgerType.PURCHASE,
                "PURCHASE-" + purchase.getId(),
                BigDecimal.ZERO,
                amount,
                purchase.getPurchaseDate(),
                "Purchase: " + purchase.getId()
        );
    }

    // 3. Record supplier payment
    @Transactional
    public void recordPayment(PurchasePayment payment) {

        if (payment == null || payment.getId() == null) {
            throw badRequest("Saved payment is required");
        }

        Purchase purchase = payment.getPurchase();

        if (purchase == null
                || purchase.getBusiness() == null
                || purchase.getSupplier() == null) {
            throw badRequest("Payment purchase details are required");
        }

        if (purchase.getStatus() != PurchaseStatus.RECEIVED) {
            throw badRequest("Payment is allowed only for received purchases");
        }

        BigDecimal amount = normalizeAmount(payment.getAmount());

        validatePositiveAmount(amount, "Payment amount");

        Supplier supplier = getLockedSupplier(
                purchase.getBusiness().getId(),
                purchase.getSupplier().getId()
        );

        recordTransaction(
                supplier,
                SupplierLedgerType.PAYMENT,
                "PAYMENT-" + payment.getId(),
                amount,
                BigDecimal.ZERO,
                payment.getPaymentDate(),
                "Payment for purchase: " + purchase.getId()
        );
    }

    // 4. Record purchase return
    @Transactional
    public void recordPurchaseReturn(PurchaseReturn purchaseReturn) {

        if (purchaseReturn == null || purchaseReturn.getId() == null) {
            throw badRequest("Saved purchase return is required");
        }

        Purchase purchase = purchaseReturn.getPurchase();

        if (purchase == null
                || purchase.getBusiness() == null
                || purchase.getSupplier() == null) {
            throw badRequest("Purchase return details are required");
        }

        if (purchaseReturn.getBusiness() == null
                || !purchaseReturn.getBusiness().getId()
                .equals(purchase.getBusiness().getId())) {
            throw badRequest("Purchase return business mismatch");
        }

        if (!"COMPLETED".equalsIgnoreCase(purchaseReturn.getStatus())) {
            throw badRequest("Only completed purchase returns can be recorded");
        }

        BigDecimal amount = normalizeAmount(
                purchaseReturn.getTotalAmount()
        );

        validatePositiveAmount(amount, "Purchase return amount");

        Supplier supplier = getLockedSupplier(
                purchase.getBusiness().getId(),
                purchase.getSupplier().getId()
        );

        recordTransaction(
                supplier,
                SupplierLedgerType.PURCHASE_RETURN,
                "PURCHASE-RETURN-" + purchaseReturn.getId(),
                amount,
                BigDecimal.ZERO,
                purchaseReturn.getReturnDate(),
                "Purchase return: " + purchaseReturn.getReturnNumber()
        );
    }

    // 5. Common transaction method
    private void recordTransaction(
            Supplier supplier,
            SupplierLedgerType type,
            String referenceNumber,
            BigDecimal debit,
            BigDecimal credit,
            LocalDate transactionDate,
            String description
    ) {

        if (supplier == null || supplier.getId() == null) {
            throw badRequest("Valid supplier is required");
        }

        if (type == null) {
            throw badRequest("Transaction type is required");
        }

        if (referenceNumber == null || referenceNumber.isBlank()) {
            throw badRequest("Transaction reference is required");
        }

        Long businessId = supplier.getBusiness().getId();
        Long supplierId = supplier.getId();

        BigDecimal debitAmount = normalizeAmount(debit);
        BigDecimal creditAmount = normalizeAmount(credit);

        if (debitAmount.compareTo(BigDecimal.ZERO) < 0
                || creditAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw badRequest("Ledger amounts cannot be negative");
        }

        if (debitAmount.compareTo(BigDecimal.ZERO) > 0
                && creditAmount.compareTo(BigDecimal.ZERO) > 0) {
            throw badRequest("Debit and credit cannot both be positive");
        }

        if (debitAmount.compareTo(BigDecimal.ZERO) == 0
                && creditAmount.compareTo(BigDecimal.ZERO) == 0) {
            throw badRequest("Ledger transaction amount cannot be zero");
        }

        // Duplicate transaction protection
        boolean alreadyExists =
                ledgerRepository
                        .existsByBusiness_IdAndSupplier_IdAndTransactionTypeAndReferenceNumber(
                                businessId,
                                supplierId,
                                type,
                                referenceNumber
                        );

        if (alreadyExists) {
            return;
        }

        BigDecimal previousBalance = ledgerRepository
                .findTopByBusiness_IdAndSupplier_IdOrderByIdDesc(
                        businessId,
                        supplierId
                )
                .map(SupplierLedger::getBalanceAfter)
                .map(this::normalizeAmount)
                .orElse(BigDecimal.ZERO.setScale(2));

        // Supplier payable = Credit - Debit
        BigDecimal newBalance = previousBalance
                .add(creditAmount)
                .subtract(debitAmount)
                .setScale(2, RoundingMode.UNNECESSARY);

        SupplierLedger ledger = new SupplierLedger();

        ledger.setBusiness(supplier.getBusiness());
        ledger.setSupplier(supplier);
        ledger.setTransactionType(type);
        ledger.setReferenceNumber(referenceNumber);
        ledger.setDebitAmount(debitAmount);
        ledger.setCreditAmount(creditAmount);
        ledger.setBalanceAfter(newBalance);
        ledger.setTransactionDate(
                transactionDate != null ? transactionDate : LocalDate.now()
        );
        ledger.setDescription(description);

        ledgerRepository.save(ledger);
    }

    // 6. Get supplier ledger history
    @Transactional(readOnly = true)
    public List<SupplierLedgerResponse> getSupplierLedger(
            Long businessId,
            Long supplierId
    ) {

        verifySupplier(businessId, supplierId);

        return ledgerRepository
                .findByBusiness_IdAndSupplier_IdOrderByTransactionDateDescIdDesc(
                        businessId,
                        supplierId
                )
                .stream()
                .map(SupplierLedgerResponse::from)
                .toList();
    }

    // 7. Get current outstanding balance
    @Transactional(readOnly = true)
    public BigDecimal getOutstandingBalance(
            Long businessId,
            Long supplierId
    ) {

        verifySupplier(businessId, supplierId);

        return ledgerRepository
                .findTopByBusiness_IdAndSupplier_IdOrderByIdDesc(
                        businessId,
                        supplierId
                )
                .map(SupplierLedger::getBalanceAfter)
                .orElse(BigDecimal.ZERO.setScale(2));
    }

    // 8. Get locked supplier
    private Supplier getLockedSupplier(
            Long businessId,
            Long supplierId
    ) {

        if (businessId == null || businessId <= 0
                || supplierId == null || supplierId <= 0) {
            throw badRequest("Invalid business or supplier ID");
        }

        return supplierRepository
                .findByIdAndBusinessIdForUpdate(supplierId, businessId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Supplier not found"
                        )
                );
    }

    // 9. Verify supplier
    private void verifySupplier(
            Long businessId,
            Long supplierId
    ) {

        if (businessId == null || businessId <= 0
                || supplierId == null || supplierId <= 0) {
            throw badRequest("Invalid business or supplier ID");
        }

        boolean exists = supplierRepository
                .existsByIdAndBusiness_Id(supplierId, businessId);

        if (!exists) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Supplier not found"
            );
        }
    }

    // 10. Validate positive amount
    private void validatePositiveAmount(
            BigDecimal amount,
            String fieldName
    ) {

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest(fieldName + " must be greater than zero");
        }
    }

    // 11. Normalize amount
    private BigDecimal normalizeAmount(BigDecimal amount) {

        if (amount == null) {
            return BigDecimal.ZERO.setScale(2);
        }

        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw badRequest("Amount cannot have more than 2 decimal places");
        }
    }

    // 12. Bad request exception
    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
