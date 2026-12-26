package com.smartbill_backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SalesReturnItemRequest(

        @NotNull(message = "Invoice item ID is required")
        Long invoiceItemId,

        @NotNull(message = "Return quantity is required")
        @Positive(message = "Return quantity must be greater than zero")
        Integer quantity

) {
}