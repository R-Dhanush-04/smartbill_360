
package com.smartbill_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Gstr1InvoiceResponse {

    private Long invoiceId;
    private String invoiceNumber;
    private LocalDateTime invoiceDate;
    private String customerName;
    private String customerGstNumber;
    private String placeOfSupplyStateCode;

    private BigDecimal taxableAmount;
    private BigDecimal cgstAmount;
    private BigDecimal sgstAmount;
    private BigDecimal igstAmount;
    private BigDecimal totalGstAmount;
    private BigDecimal totalInvoiceValue;

    public Gstr1InvoiceResponse(
            Long invoiceId,
            String invoiceNumber,
            LocalDateTime invoiceDate,
            String customerName,
            String customerGstNumber,
            String placeOfSupplyStateCode,
            BigDecimal taxableAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal totalGstAmount,
            BigDecimal totalInvoiceValue) {

        this.invoiceId = invoiceId;
        this.invoiceNumber = invoiceNumber;
        this.invoiceDate = invoiceDate;
        this.customerName = customerName;
        this.customerGstNumber = customerGstNumber;
        this.placeOfSupplyStateCode = placeOfSupplyStateCode;
        this.taxableAmount = taxableAmount;
        this.cgstAmount = cgstAmount;
        this.sgstAmount = sgstAmount;
        this.igstAmount = igstAmount;
        this.totalGstAmount = totalGstAmount;
        this.totalInvoiceValue = totalInvoiceValue;
    }

    public Long getInvoiceId() {
        return invoiceId;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public LocalDateTime getInvoiceDate() {
        return invoiceDate;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerGstNumber() {
        return customerGstNumber;
    }

    public String getPlaceOfSupplyStateCode() {
        return placeOfSupplyStateCode;
    }

    public BigDecimal getTaxableAmount() {
        return taxableAmount;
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
