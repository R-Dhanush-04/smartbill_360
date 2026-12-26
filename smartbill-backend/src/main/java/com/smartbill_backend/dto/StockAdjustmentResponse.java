
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.StockAdjustment;
import com.smartbill_backend.entity.StockAdjustmentType;

import java.time.LocalDateTime;

public class StockAdjustmentResponse {

    private Long id;
    private Long businessId;
    private Long branchId;
    private String branchName;
    private Long productId;
    private String productName;
    private String sku;
    private StockAdjustmentType adjustmentType;
    private Integer quantity;
    private Integer previousStock;
    private Integer newStock;
    private String note;
    private LocalDateTime createdAt;

    public StockAdjustmentResponse(StockAdjustment adjustment) {

        this.id = adjustment.getId();

        this.businessId = adjustment.getBusiness().getId();

        this.branchId = adjustment.getBranch().getId();
        this.branchName = adjustment.getBranch().getName();

        this.productId = adjustment.getProduct().getId();
        this.productName = adjustment.getProduct().getName();
        this.sku = adjustment.getProduct().getSku();

        this.adjustmentType = adjustment.getAdjustmentType();
        this.quantity = adjustment.getQuantity();
        this.previousStock = adjustment.getPreviousStock();
        this.newStock = adjustment.getNewStock();
        this.note = adjustment.getNote();
        this.createdAt = adjustment.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getBusinessId() {
        return businessId;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getSku() {
        return sku;
    }

    public StockAdjustmentType getAdjustmentType() {
        return adjustmentType;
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

