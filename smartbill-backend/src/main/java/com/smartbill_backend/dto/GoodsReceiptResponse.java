
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.GoodsReceipt;
import com.smartbill_backend.entity.GoodsReceiptItem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class GoodsReceiptResponse {

    private Long id;
    private String receiptNumber;
    private Long purchaseId;
    private String purchaseNumber;
    private Long branchId;
    private LocalDateTime receivedAt;
    private String notes;
    private List<ItemResponse> items;

    public static GoodsReceiptResponse from(GoodsReceipt receipt) {

        GoodsReceiptResponse response = new GoodsReceiptResponse();

        response.id = receipt.getId();
        response.receiptNumber = receipt.getReceiptNumber();
        response.purchaseId = receipt.getPurchase().getId();
        response.purchaseNumber = receipt.getPurchase().getPurchaseNumber();
        response.branchId = receipt.getBranch().getId();
        response.receivedAt = receipt.getReceivedAt();
        response.notes = receipt.getNotes();

        response.items = receipt.getItems()
                .stream()
                .map(ItemResponse::from)
                .toList();

        return response;
    }

    public Long getId() {
        return id;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public Long getPurchaseId() {
        return purchaseId;
    }

    public String getPurchaseNumber() {
        return purchaseNumber;
    }

    public Long getBranchId() {
        return branchId;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public String getNotes() {
        return notes;
    }

    public List<ItemResponse> getItems() {
        return items;
    }

    public static class ItemResponse {

        private Long purchaseItemId;
        private Long productId;
        private String productName;
        private BigDecimal receivedQuantity;

        public static ItemResponse from(GoodsReceiptItem item) {

            ItemResponse response = new ItemResponse();

            response.purchaseItemId = item.getPurchaseItem().getId();
            response.productId = item.getProduct().getId();
            response.productName = item.getProduct().getName();
            response.receivedQuantity = item.getReceivedQuantity();

            return response;
        }

        public Long getPurchaseItemId() {
            return purchaseItemId;
        }

        public Long getProductId() {
            return productId;
        }

        public String getProductName() {
            return productName;
        }

        public BigDecimal getReceivedQuantity() {
            return receivedQuantity;
        }
    }
}
