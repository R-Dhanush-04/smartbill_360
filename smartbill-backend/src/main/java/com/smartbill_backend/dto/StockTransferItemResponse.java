
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.StockTransferItem;

import java.math.BigDecimal;

public class StockTransferItemResponse {

    private Long productId;
    private String productName;
    private String sku;
    private Integer requestedQuantity;
    private Integer dispatchedQuantity;
    private Integer receivedQuantity;
    private BigDecimal transferredUnitCost;
    public StockTransferItemResponse() {
    }



    public static StockTransferItemResponse from(StockTransferItem item) {

        StockTransferItemResponse response = new StockTransferItemResponse();
        response.setTransferredUnitCost(item.getTransferredUnitCost());
        response.setProductId(item.getProduct().getId());
        response.setProductName(item.getProduct().getName());
        response.setSku(item.getProduct().getSku());
        response.setRequestedQuantity(item.getRequestedQuantity());
        response.setDispatchedQuantity(item.getDispatchedQuantity());
        response.setReceivedQuantity(item.getReceivedQuantity());

        return response;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getRequestedQuantity() {
        return requestedQuantity;
    }

    public void setRequestedQuantity(Integer requestedQuantity) {
        this.requestedQuantity = requestedQuantity;
    }

    public Integer getDispatchedQuantity() {
        return dispatchedQuantity;
    }

    public void setDispatchedQuantity(Integer dispatchedQuantity) {
        this.dispatchedQuantity = dispatchedQuantity;
    }

    public Integer getReceivedQuantity() {
        return receivedQuantity;
    }

    public void setReceivedQuantity(Integer receivedQuantity) {
        this.receivedQuantity = receivedQuantity;
    }
    public BigDecimal getTransferredUnitCost() {
        return transferredUnitCost;
    }

    public void setTransferredUnitCost(BigDecimal transferredUnitCost) {
        this.transferredUnitCost = transferredUnitCost;
    }
}
