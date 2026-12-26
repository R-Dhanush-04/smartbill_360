package com.smartbill_backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;
import java.util.List;

public class PurchaseReturnRequest {

    @NotNull
    @Positive
    private Long purchaseId;

    @PastOrPresent(message = "Return date cannot be in the future")
    private LocalDate returnDate;

    @Size(max = 500)
    private String reason;

    @NotEmpty
    @Size(max = 200)
    private List<@Valid PurchaseReturnItemRequest> items;



    public Long getPurchaseId() {
        return purchaseId;
    }

    public void setPurchaseId(Long purchaseId) {
        this.purchaseId = purchaseId;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<PurchaseReturnItemRequest> getItems() {
        return items;
    }

    public void setItems(List<PurchaseReturnItemRequest> items) {
        this.items = items;
    }
}