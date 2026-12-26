package com.smartbill_backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SalesReturnRequest(

        @NotNull
        Long invoiceId,

        @Size(max = 500)
        String reason,

        @NotEmpty(message = "At least one return item is required")
        List<@Valid SalesReturnItemRequest> items

) {
}