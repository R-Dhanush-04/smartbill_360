
package com.smartbill_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DailySalesResponse {

    private LocalDate date;
    private BigDecimal totalSales;
    private long invoiceCount;

    public DailySalesResponse(
            LocalDate date,
            BigDecimal totalSales,
            long invoiceCount) {

        this.date = date;
        this.totalSales = totalSales;
        this.invoiceCount = invoiceCount;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public long getInvoiceCount() {
        return invoiceCount;
    }
}
