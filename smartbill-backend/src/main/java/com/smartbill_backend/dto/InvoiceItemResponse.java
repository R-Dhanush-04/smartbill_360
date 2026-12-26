
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.InvoiceItem;

import java.math.BigDecimal;

public class InvoiceItemResponse {

    private Long id;
    private Long productId;
    private String productName;
    private String productSku;
    private String hsnCode;

    private BigDecimal unitPrice;
    private Integer quantity;

    private BigDecimal grossAmount;
    private BigDecimal discountAmount;
    private BigDecimal taxableAmount;

    private BigDecimal gstRate;
    private BigDecimal gstAmount;

    private BigDecimal cgstAmount;
    private BigDecimal sgstAmount;
    private BigDecimal igstAmount;

    private BigDecimal lineTotal;

    public InvoiceItemResponse(InvoiceItem item) {

        this.id = item.getId();
        this.productId = item.getProduct() != null ? item.getProduct().getId() : null;
        this.productName = item.getProductName();
        this.productSku = item.getProductSku();
        this.hsnCode = item.getHsnCode();
        this.unitPrice = item.getUnitPrice();
        this.quantity = item.getQuantity();
        this.grossAmount = item.getGrossAmount();
        this.discountAmount = item.getDiscountAmount();
        this.taxableAmount = item.getTaxableAmount();

        this.gstRate = item.getGstRate();
        this.gstAmount = item.getGstAmount();

        this.cgstAmount = item.getCgstAmount();
        this.sgstAmount = item.getSgstAmount();
        this.igstAmount = item.getIgstAmount();

        this.lineTotal = item.getLineTotal();
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getProductSku() {
        return productSku;
    }

    public String getHsnCode() {
        return hsnCode;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getGrossAmount() {
        return grossAmount;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public BigDecimal getTaxableAmount() {
        return taxableAmount;
    }

    public BigDecimal getGstRate() {
        return gstRate;
    }

    public BigDecimal getGstAmount() {
        return gstAmount;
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

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
