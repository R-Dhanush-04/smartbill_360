
package com.smartbill_backend.repository;

import java.math.BigDecimal;

public interface SalesPeriodProjection {

    String getPeriod();

    BigDecimal getTotalSales();

    Long getInvoiceCount();
}
