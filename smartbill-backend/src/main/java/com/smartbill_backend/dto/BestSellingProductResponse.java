
package com.smartbill_backend.dto;

import java.math.BigDecimal;

public class BestSellingProductResponse {

    private Long productId;
    private String productName;
    private String productSku;
    private Long totalQuantitySold;
    private BigDecimal totalSales;

    public BestSellingProductResponse(
            Long productId,
            String productName,
            String productSku,
            Long totalQuantitySold,
            BigDecimal totalSales) {

        this.productId = productId;
        this.productName = productName;
        this.productSku = productSku;
        this.totalQuantitySold = totalQuantitySold;
        this.totalSales = totalSales;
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

    public Long getTotalQuantitySold() {
        return totalQuantitySold;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }
}
