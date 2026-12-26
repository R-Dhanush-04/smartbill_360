
package com.smartbill_backend.dto;

public class BranchStockReportResponse {

    private Long branchId;
    private String branchName;

    private Long productId;
    private String productName;
    private String productSku;

    private Integer quantity;
    private boolean lowStock;

    public BranchStockReportResponse(
            Long branchId,
            String branchName,
            Long productId,
            String productName,
            String productSku,
            Integer quantity,
            boolean lowStock) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.productId = productId;
        this.productName = productName;
        this.productSku = productSku;
        this.quantity = quantity;
        this.lowStock = lowStock;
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

    public String getProductSku() {
        return productSku;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public boolean isLowStock() {
        return lowStock;
    }
}
