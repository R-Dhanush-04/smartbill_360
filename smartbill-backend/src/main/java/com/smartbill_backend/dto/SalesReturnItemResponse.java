package com.smartbill_backend.dto;

import java.math.BigDecimal;

public record SalesReturnItemResponse(

        Long invoiceItemId,
        Long productId,
        String productName,
        Integer returnedQuantity,
        BigDecimal refundAmount

) {
}