package com.smartbill_backend.dto;

import com.smartbill_backend.entity.PurchaseReturn;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseReturnResponse(
        Long id,
        String returnNumber,
        Long purchaseId,
        LocalDate returnDate,
        BigDecimal totalAmount,
        String reason,
        String status,
        List<PurchaseReturnItemResponse> items
) {
    public static PurchaseReturnResponse from(PurchaseReturn purchaseReturn) {
        return new PurchaseReturnResponse(
                purchaseReturn.getId(),
                purchaseReturn.getReturnNumber(),
                purchaseReturn.getPurchase().getId(),
                purchaseReturn.getReturnDate(),
                purchaseReturn.getTotalAmount(),
                purchaseReturn.getReason(),
                purchaseReturn.getStatus(),
                purchaseReturn.getItems().stream()
                        .map(PurchaseReturnItemResponse::from)
                        .toList()
        );
    }
}