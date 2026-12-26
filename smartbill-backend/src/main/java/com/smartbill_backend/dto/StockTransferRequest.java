
package com.smartbill_backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class StockTransferRequest {

    @NotNull(message = "Source branch is required")
    @Positive(message = "Source branch ID must be positive")
    private Long sourceBranchId;

    @NotNull(message = "Destination branch is required")
    @Positive(message = "Destination branch ID must be positive")
    private Long destinationBranchId;

    @Size(max = 500, message = "Note cannot exceed 500 characters")
    private String note;

    @NotEmpty(message = "At least one product is required")
    @Valid
    private List<StockTransferItemRequest> items;

    public StockTransferRequest() {
    }

    public Long getSourceBranchId() {
        return sourceBranchId;
    }

    public void setSourceBranchId(Long sourceBranchId) {
        this.sourceBranchId = sourceBranchId;
    }

    public Long getDestinationBranchId() {
        return destinationBranchId;
    }

    public void setDestinationBranchId(Long destinationBranchId) {
        this.destinationBranchId = destinationBranchId;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public List<StockTransferItemRequest> getItems() {
        return items;
    }

    public void setItems(List<StockTransferItemRequest> items) {
        this.items = items;
    }
}
