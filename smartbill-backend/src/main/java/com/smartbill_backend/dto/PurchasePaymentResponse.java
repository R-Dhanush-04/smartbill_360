package com.smartbill_backend.dto;

import com.smartbill_backend.entity.PurchasePayment;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchasePaymentResponse(
        Long id,
        Long purchaseId,
        BigDecimal amount,
        LocalDate paymentDate,
        String paymentMethod,
        String referenceNumber,
        String notes
) {
    public static PurchasePaymentResponse from(PurchasePayment payment) {
        return new PurchasePaymentResponse(
                payment.getId(),
                payment.getPurchase().getId(),
                payment.getAmount(),
                payment.getPaymentDate(),
                payment.getPaymentMethod(),
                payment.getReferenceNumber(),
                payment.getNotes()
        );
    }
}