package com.smartbill_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class GstSummaryResponse {

    private LocalDate startDate;
    private LocalDate endDate;
    private Long invoiceCount;

    private BigDecimal taxableValue;
    private BigDecimal cgstAmount;
    private BigDecimal sgstAmount;
    private BigDecimal igstAmount;
    private BigDecimal totalGstAmount;
    private BigDecimal totalInvoiceValue;

    public GstSummaryResponse(
            LocalDate startDate,
            LocalDate endDate,
            Long invoiceCount,
            BigDecimal taxableValue,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal totalGstAmount,
            BigDecimal totalInvoiceValue) {

        this.startDate = startDate;
        this.endDate = endDate;
        this.invoiceCount = invoiceCount;
        this.taxableValue = taxableValue;
        this.cgstAmount = cgstAmount;
        this.sgstAmount = sgstAmount;
        this.igstAmount = igstAmount;
        this.totalGstAmount = totalGstAmount;
        this.totalInvoiceValue = totalInvoiceValue;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Long getInvoiceCount() {
        return invoiceCount;
    }

    public BigDecimal getTaxableValue() {
        return taxableValue;
    }

    public BigDecimal getCgstAmount() {
        return cgstAmount;
    }

    public BigDecimal getSgstAmount() {
        return sgstAmount;
    }

    public BigDecimal getIgstAmount() {
        return igstAmount;
    }

    public BigDecimal getTotalGstAmount() {
        return totalGstAmount;
    }

    public BigDecimal getTotalInvoiceValue() {
        return totalInvoiceValue;
    }
}