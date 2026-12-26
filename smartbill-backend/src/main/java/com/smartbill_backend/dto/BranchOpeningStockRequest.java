
package com.smartbill_backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public class BranchOpeningStockRequest {

    @NotNull
    @Positive
    private Long productId;

    @NotNull
    @PositiveOrZero
    private Integer quantity;

    public BranchOpeningStockRequest() {
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
