
package com.smartbill_backend.dto;

import java.util.List;

public class GoodsReceiptRequest {

    private Long purchaseId;

    private String notes;

    private List<GoodsReceiptItemRequest> items;

    public GoodsReceiptRequest() {
    }

    public Long getPurchaseId() {
        return purchaseId;
    }

    public void setPurchaseId(Long purchaseId) {
        this.purchaseId = purchaseId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public List<GoodsReceiptItemRequest> getItems() {
        return items;
    }

    public void setItems(List<GoodsReceiptItemRequest> items) {
        this.items = items;
    }
}
