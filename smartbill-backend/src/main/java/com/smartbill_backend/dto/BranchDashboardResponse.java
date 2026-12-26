
package com.smartbill_backend.dto;

import java.math.BigDecimal;

public class BranchDashboardResponse {

    private Long branchId;
    private String branchName;

    private long totalInvoices;

    private BigDecimal totalSales;
    private BigDecimal totalGst;
    private BigDecimal totalOutstanding;

    public BranchDashboardResponse(
            Long branchId,
            String branchName,
            long totalInvoices,
            BigDecimal totalSales,
            BigDecimal totalGst,
            BigDecimal totalOutstanding) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.totalInvoices = totalInvoices;
        this.totalSales = totalSales;
        this.totalGst = totalGst;
        this.totalOutstanding = totalOutstanding;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public long getTotalInvoices() {
        return totalInvoices;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public BigDecimal getTotalGst() {
        return totalGst;
    }

    public BigDecimal getTotalOutstanding() {
        return totalOutstanding;
    }
}
