package com.smartbill_backend.dto;

import java.math.BigDecimal;

public record SupplierOutstandingResponse(
        Long supplierId,
        String supplierName,
        BigDecimal openingBalance,
        BigDecimal totalPurchases,
        BigDecimal totalPaid,
        BigDecimal totalReturns,
        BigDecimal outstandingAmount
) {
}