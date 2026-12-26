
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.StockMovement;
import com.smartbill_backend.entity.StockMovementType;

import java.time.LocalDateTime;
import java.util.Objects;

public class StockMovementResponse {

    private final Long id;
    private final Long productId;
    private final String productName;
    private final String productSku;

    private final Long branchId;
    private final String branchName;

    private final StockMovementType movementType;
    private final Integer quantity;
    private final Integer previousStock;
    private final Integer newStock;
    private final String note;
    private final LocalDateTime createdAt;

    public StockMovementResponse(StockMovement movement) {

        Objects.requireNonNull(
                movement,
                "Stock movement cannot be null"
        );

        if (movement.getProduct() == null) {
            throw new IllegalArgumentException(
                    "Stock movement product cannot be null"
            );
        }

        this.id = movement.getId();
        this.productId = movement.getProduct().getId();
        this.productName = movement.getProduct().getName();
        this.productSku = movement.getProduct().getSku();

        this.branchId = movement.getBranch() != null
                ? movement.getBranch().getId()
                : null;

        this.branchName = movement.getBranch() != null
                ? movement.getBranch().getName()
                : null;

        this.movementType = movement.getMovementType();
        this.quantity = movement.getQuantity();
        this.previousStock = movement.getPreviousStock();
        this.newStock = movement.getNewStock();
        this.note = movement.getNote();
        this.createdAt = movement.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getProductSku() {
        return productSku;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public StockMovementType getMovementType() {
        return movementType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public Integer getPreviousStock() {
        return previousStock;
    }

    public Integer getNewStock() {
        return newStock;
    }

    public String getNote() {
        return note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
