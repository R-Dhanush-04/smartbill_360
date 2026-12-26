
package com.smartbill_backend.dto;

import java.math.BigDecimal;
import java.util.List;

public class SalesAnalyticsResponse {

    private String period;

    private BigDecimal totalSales;

    private long invoiceCount;

    private BigDecimal averageInvoiceValue;

    private List<DailySalesResponse> dailySales;

    // Constructor for daily, monthly and yearly analytics
    public SalesAnalyticsResponse(
            String period,
            BigDecimal totalSales,
            long invoiceCount) {

        this(
                period,
                totalSales,
                invoiceCount,
                calculateAverage(totalSales, invoiceCount),
                List.of()
        );
    }

    // Constructor with complete period analytics
    public SalesAnalyticsResponse(
            String period,
            BigDecimal totalSales,
            long invoiceCount,
            BigDecimal averageInvoiceValue,
            List<DailySalesResponse> dailySales) {

        this.period = period;

        this.totalSales = totalSales != null
                ? totalSales
                : BigDecimal.ZERO;

        this.invoiceCount = invoiceCount;

        this.averageInvoiceValue = averageInvoiceValue != null
                ? averageInvoiceValue
                : BigDecimal.ZERO;

        this.dailySales = dailySales != null
                ? dailySales
                : List.of();
    }

    // Constructor for overall sales analytics summary
    public SalesAnalyticsResponse(
            BigDecimal totalSales,
            long invoiceCount,
            BigDecimal averageInvoiceValue,
            List<DailySalesResponse> dailySales) {

        this.totalSales = totalSales != null
                ? totalSales
                : BigDecimal.ZERO;

        this.invoiceCount = invoiceCount;

        this.averageInvoiceValue = averageInvoiceValue != null
                ? averageInvoiceValue
                : BigDecimal.ZERO;

        this.dailySales = dailySales != null
                ? dailySales
                : List.of();
    }

    // Calculate average invoice value
    private static BigDecimal calculateAverage(
            BigDecimal totalSales,
            long invoiceCount) {

        if (invoiceCount <= 0 || totalSales == null) {
            return BigDecimal.ZERO;
        }

        return totalSales.divide(
                BigDecimal.valueOf(invoiceCount),
                2,
                java.math.RoundingMode.HALF_UP
        );
    }

    public String getPeriod() {
        return period;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public long getInvoiceCount() {
        return invoiceCount;
    }

    public BigDecimal getAverageInvoiceValue() {
        return averageInvoiceValue;
    }

    public List<DailySalesResponse> getDailySales() {
        return dailySales;
    }
}
