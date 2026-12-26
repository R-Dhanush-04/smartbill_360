
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Invoice;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class InvoiceResponse {

    private Long id;
    private String invoiceNumber;

    private Long customerId;
    private String customerName;
    private String customerGstNumber;
    private String customerStateCode;

    private String sellerGstNumber;
    private String sellerLegalName;

    private Long branchId;
    private String branchName;

    private Long createdById;
    private String createdByName;

    private String branchStateCode;
    private String placeOfSupplyStateCode;

    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private BigDecimal taxableAmount;

    private BigDecimal cgstAmount;
    private BigDecimal sgstAmount;
    private BigDecimal igstAmount;
    private BigDecimal totalGstAmount;

    private BigDecimal totalAmount;

    private BigDecimal paidAmount;
    private String paymentStatus;

    private LocalDateTime createdAt;

    private List<InvoiceItemResponse> items;

    public InvoiceResponse(Invoice invoice) {

        Objects.requireNonNull(invoice, "Invoice cannot be null");

        this.id = invoice.getId();
        this.invoiceNumber = invoice.getInvoiceNumber();

        // GST snapshots
        this.sellerGstNumber = invoice.getSellerGstNumber();
        this.sellerLegalName = invoice.getSellerLegalName();

        this.customerGstNumber = invoice.getCustomerGstNumber();
        this.customerStateCode = invoice.getCustomerStateCode();

        // Customer details
        if (invoice.getCustomer() != null) {
            this.customerId = invoice.getCustomer().getId();
        }

        this.customerName = invoice.getCustomerNameSnapshot() != null
                ? invoice.getCustomerNameSnapshot()
                : invoice.getCustomer() != null
                ? invoice.getCustomer().getName()
                : "Walk-in Customer";

        // Branch details
        if (invoice.getBranch() != null) {
            this.branchId = invoice.getBranch().getId();
            this.branchName = invoice.getBranch().getName();
        }

        // Created by details
        if (invoice.getCreatedBy() != null) {
            this.createdById = invoice.getCreatedBy().getId();
            this.createdByName = invoice.getCreatedBy().getName();
        }

        this.branchStateCode = invoice.getBranchStateCode();
        this.placeOfSupplyStateCode =
                invoice.getPlaceOfSupplyStateCode();

        this.subtotal = valueOrZero(invoice.getSubtotal());
        this.discountAmount = valueOrZero(invoice.getDiscountAmount());
        this.taxableAmount = valueOrZero(invoice.getTaxableAmount());

        this.cgstAmount = valueOrZero(invoice.getCgstAmount());
        this.sgstAmount = valueOrZero(invoice.getSgstAmount());
        this.igstAmount = valueOrZero(invoice.getIgstAmount());
        this.totalGstAmount = valueOrZero(invoice.getTotalGstAmount());

        this.totalAmount = valueOrZero(invoice.getTotalAmount());
        this.paidAmount = valueOrZero(invoice.getPaidAmount());

        this.paymentStatus = invoice.getPaymentStatus() != null
                ? invoice.getPaymentStatus().name()
                : "UNPAID";

        this.createdAt = invoice.getCreatedAt();

        this.items = invoice.getItems() != null
                ? invoice.getItems()
                .stream()
                .map(InvoiceItemResponse::new)
                .toList()
                : List.of();
    }

    private BigDecimal valueOrZero(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    public Long getId() {
        return id;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerGstNumber() {
        return customerGstNumber;
    }

    public String getCustomerStateCode() {
        return customerStateCode;
    }

    public String getSellerGstNumber() {
        return sellerGstNumber;
    }

    public String getSellerLegalName() {
        return sellerLegalName;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public String getBranchStateCode() {
        return branchStateCode;
    }

    public String getPlaceOfSupplyStateCode() {
        return placeOfSupplyStateCode;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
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

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<InvoiceItemResponse> getItems() {
        return items;
    }
}
