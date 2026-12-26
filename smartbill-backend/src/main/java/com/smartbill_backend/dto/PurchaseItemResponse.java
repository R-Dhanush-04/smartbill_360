package com.smartbill_backend.dto;

import com.smartbill_backend.entity.PurchaseItem;

import java.math.BigDecimal;

public record PurchaseItemResponse(
        Long id,
        Long productId,
        String productName,
        BigDecimal quantity,
        BigDecimal unitCost,
        BigDecimal taxPercentage,
        BigDecimal discountAmount,
        BigDecimal totalAmount
) {

    public static PurchaseItemResponse from(PurchaseItem item) {
        return new PurchaseItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getUnitCost(),
                item.getTaxPercentage(),
                item.getDiscountAmount(),
                item.getTotalAmount()
        );
    }
}