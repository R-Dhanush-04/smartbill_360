
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.BranchInventory;

public class BranchInventoryResponse {

    private Long id;
    private Long branchId;
    private String branchName;
    private Long productId;
    private String productName;
    private String sku;
    private Integer quantity;
    private Integer minimumStock;
    private Boolean lowStock;

    public BranchInventoryResponse() {
    }

    public static BranchInventoryResponse from(BranchInventory inventory) {

        BranchInventoryResponse response = new BranchInventoryResponse();

        response.setId(inventory.getId());
        response.setBranchId(inventory.getBranch().getId());
        response.setBranchName(inventory.getBranch().getName());
        response.setProductId(inventory.getProduct().getId());
        response.setProductName(inventory.getProduct().getName());
        response.setSku(inventory.getProduct().getSku());
        response.setQuantity(inventory.getQuantity());
        response.setMinimumStock(inventory.getMinimumStock());

        response.setLowStock(
                inventory.getQuantity() <= inventory.getMinimumStock()
        );

        return response;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBranchId() { return branchId; }
    public void setBranchId(Long branchId) { this.branchId = branchId; }

    public String getBranchName() { return branchName; }
    public void setBranchName(String branchName) { this.branchName = branchName; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Integer getMinimumStock() { return minimumStock; }
    public void setMinimumStock(Integer minimumStock) {
        this.minimumStock = minimumStock;
    }

    public Boolean getLowStock() { return lowStock; }
    public void setLowStock(Boolean lowStock) {
        this.lowStock = lowStock;
    }
}
