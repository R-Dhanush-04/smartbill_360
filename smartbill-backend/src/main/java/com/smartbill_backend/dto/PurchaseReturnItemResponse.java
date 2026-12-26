
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.PurchaseReturnItem;

import java.math.BigDecimal;

public record PurchaseReturnItemResponse(
        Long id,
        Long purchaseItemId,
        Long productId,
        String productName,
        BigDecimal quantity,
        BigDecimal unitCost,
        BigDecimal totalAmount
) {
    public static PurchaseReturnItemResponse from(PurchaseReturnItem item) {
        return new PurchaseReturnItemResponse(
                item.getId(),
                item.getPurchaseItem().getId(),
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getUnitCost(),
                item.getTotalAmount()
        );
    }
}
