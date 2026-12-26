
package com.smartbill_backend.repository;

import java.math.BigDecimal;

public interface BestSellingProductProjection {

    Long getProductId();

    String getProductName();

    String getProductSku();

    Long getTotalQuantitySold();

    BigDecimal getTotalSales();
}
