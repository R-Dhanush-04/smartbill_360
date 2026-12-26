
package com.smartbill_backend.dto;

import java.util.List;

public class InventoryAnalyticsResponse {

    private long totalProducts;
    private long totalStockUnits;
    private long lowStockCount;

    private List<BranchStockReportResponse> stockItems;

    public InventoryAnalyticsResponse(
            long totalProducts,
            long totalStockUnits,
            long lowStockCount,
            List<BranchStockReportResponse> stockItems) {

        this.totalProducts = totalProducts;
        this.totalStockUnits = totalStockUnits;
        this.lowStockCount = lowStockCount;
        this.stockItems = stockItems;
    }

    public long getTotalProducts() {
        return totalProducts;
    }

    public long getTotalStockUnits() {
        return totalStockUnits;
    }

    public long getLowStockCount() {
        return lowStockCount;
    }

    public List<BranchStockReportResponse> getStockItems() {
        return stockItems;
    }
}
