package com.smartbill_backend.dto;

import com.smartbill_backend.entity.SalesRefundStatus;
import com.smartbill_backend.entity.SalesReturn;
import com.smartbill_backend.entity.SalesReturnStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SalesReturnResponse(

        Long id,
        String returnNumber,
        Long invoiceId,
        BigDecimal refundAmount,
        String reason,
        SalesReturnStatus status,
        SalesRefundStatus refundStatus,
        LocalDateTime createdAt,
        List<SalesReturnItemResponse> items

) {

    public static SalesReturnResponse from(SalesReturn salesReturn) {

        List<SalesReturnItemResponse> itemResponses =
                salesReturn.getItems()
                        .stream()
                        .map(item -> new SalesReturnItemResponse(
                                item.getInvoiceItem().getId(),
                                item.getProduct().getId(),
                                item.getInvoiceItem().getProductName(),
                                item.getQuantity(),
                                item.getRefundAmount()
                        ))
                        .toList();

        return new SalesReturnResponse(
                salesReturn.getId(),
                salesReturn.getReturnNumber(),
                salesReturn.getInvoice().getId(),
                salesReturn.getRefundAmount(),
                salesReturn.getReason(),
                salesReturn.getStatus(),
                salesReturn.getRefundStatus(),
                salesReturn.getCreatedAt(),
                itemResponses
        );
    }
}