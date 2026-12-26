
package com.smartbill_backend.dto;

import java.math.BigDecimal;

public class DashboardResponse {

    private long totalProducts;
    private long totalCustomers;
    private long totalEmployees;
    private long totalInvoices;

    private BigDecimal totalSales;
    private BigDecimal totalGst;
    private BigDecimal totalOutstanding;

    public DashboardResponse(
            long totalProducts,
            long totalCustomers,
            long totalEmployees,
            long totalInvoices,
            BigDecimal totalSales,
            BigDecimal totalGst,
            BigDecimal totalOutstanding) {

        this.totalProducts = totalProducts;
        this.totalCustomers = totalCustomers;
        this.totalEmployees = totalEmployees;
        this.totalInvoices = totalInvoices;
        this.totalSales = totalSales;
        this.totalGst = totalGst;
        this.totalOutstanding = totalOutstanding;
    }

    public long getTotalProducts() {
        return totalProducts;
    }

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public long getTotalEmployees() {
        return totalEmployees;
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
