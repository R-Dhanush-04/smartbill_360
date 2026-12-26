package com.smartbill_backend.dto;

import com.smartbill_backend.entity.CustomerLedger;
import com.smartbill_backend.entity.CustomerLedgerType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CustomerLedgerResponse(

        Long id,
        Long customerId,
        String customerName,
        CustomerLedgerType transactionType,
        String referenceNumber,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        BigDecimal balanceAfter,
        String description,
        LocalDate transactionDate,
        LocalDateTime createdAt

) {

    public static CustomerLedgerResponse from(
            CustomerLedger ledger
    ) {

        return new CustomerLedgerResponse(
                ledger.getId(),
                ledger.getCustomer().getId(),
                ledger.getCustomer().getName(),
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