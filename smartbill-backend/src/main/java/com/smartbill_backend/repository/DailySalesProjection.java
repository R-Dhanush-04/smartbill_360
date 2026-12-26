
package com.smartbill_backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface DailySalesProjection {

    LocalDate getSalesDate();

    BigDecimal getTotalSales();

    Long getInvoiceCount();
}
