
package com.smartbill_backend.dto;

public class LowStockAlertResponse {

    private Long branchId;
    private String branchName;

    private Long productId;
    private String productName;

    private Integer currentStock;
    private Integer minimumStock;
    private Integer suggestedReorderQuantity;

    private String alertStatus;

    public LowStockAlertResponse(
            Long branchId,
            String branchName,
            Long productId,
            String productName,
            Integer currentStock,
            Integer minimumStock,
            Integer suggestedReorderQuantity,
            String alertStatus) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.productId = productId;
        this.productName = productName;
        this.currentStock = currentStock;
        this.minimumStock = minimumStock;
        this.suggestedReorderQuantity = suggestedReorderQuantity;
        this.alertStatus = alertStatus;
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

    public Integer getCurrentStock() {
        return currentStock;
    }

    public Integer getMinimumStock() {
        return minimumStock;
    }

    public Integer getSuggestedReorderQuantity() {
        return suggestedReorderQuantity;
    }

    public String getAlertStatus() {
        return alertStatus;
    }
}
