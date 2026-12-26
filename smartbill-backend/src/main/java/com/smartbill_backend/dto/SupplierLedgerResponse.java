
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.SupplierLedger;
import com.smartbill_backend.entity.SupplierLedgerType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record SupplierLedgerResponse(

        Long id,
        Long supplierId,
        String supplierName,
        SupplierLedgerType transactionType,
        String referenceNumber,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        BigDecimal balanceAfter,
        String description,
        LocalDate transactionDate,
        LocalDateTime createdAt

) {

    public static SupplierLedgerResponse from(SupplierLedger ledger) {

        return new SupplierLedgerResponse(
                ledger.getId(),
                ledger.getSupplier().getId(),
                ledger.getSupplier().getName(),
                ledger.getTransactionType(),
                ledger.getReferenceNumber(),
                ledger.getDebitAmount(),
                ledger.getCreditAmount(),
                ledger.getBalanceAfter(),
                ledger.getDescription(),
                ledger.getTransactionDate(),
                ledger.getCreatedAt()
        );
    }
}
