package com.smartbill_backend.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class PurchaseReturnItemRequest {

    @NotNull
    @Positive
    private Long purchaseItemId;

    @NotNull
    @DecimalMin("0.001")
    @Digits(integer = 9, fraction = 3)
    private BigDecimal quantity;

    public Long getPurchaseItemId() {
        return purchaseItemId;
    }

    public void setPurchaseItemId(Long purchaseItemId) {
        this.purchaseItemId = purchaseItemId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }
}