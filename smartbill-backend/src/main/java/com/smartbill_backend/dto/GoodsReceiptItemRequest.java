
package com.smartbill_backend.dto;

import java.math.BigDecimal;

public class GoodsReceiptItemRequest {

    private Long purchaseItemId;
    private BigDecimal receivedQuantity;

    public Long getPurchaseItemId() {
        return purchaseItemId;
    }

    public void setPurchaseItemId(Long purchaseItemId) {
        this.purchaseItemId = purchaseItemId;
    }

    public BigDecimal getReceivedQuantity() {
        return receivedQuantity;
    }

    public void setReceivedQuantity(BigDecimal receivedQuantity) {
        this.receivedQuantity = receivedQuantity;
    }
}
