
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Purchase;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseResponse(
        Long id,
        String purchaseNumber,
        Long supplierId,
        String supplierName,
        Long branchId,
        String branchName,
        String supplierInvoiceNumber,
        LocalDate purchaseDate,
        LocalDate dueDate,
        BigDecimal subtotal,
        BigDecimal taxAmount,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal outstandingAmount,
        BigDecimal returnedAmount,
        String status,
        String notes,
        List<PurchaseItemResponse> items
) {

    public static PurchaseResponse from(Purchase purchase) {

        List<PurchaseItemResponse> items =
                purchase.getItems().stream()
                        .map(PurchaseItemResponse::from)
                        .toList();

        BigDecimal paid = purchase.getPaidAmount() == null
                ? BigDecimal.ZERO
                : purchase.getPaidAmount();

        BigDecimal returned = purchase.getReturnedAmount() == null
                ? BigDecimal.ZERO
                : purchase.getReturnedAmount();

        BigDecimal outstanding = purchase.getTotalAmount()
                .subtract(paid)
                .subtract(returned);

        return new PurchaseResponse(
                purchase.getId(),
                purchase.getPurchaseNumber(),
                purchase.getSupplier().getId(),
                purchase.getSupplier().getName(),
                purchase.getBranch() != null ? purchase.getBranch().getId() : null,
                purchase.getBranch() != null ? purchase.getBranch().getName() : null,
                purchase.getSupplierInvoiceNumber(),
                purchase.getPurchaseDate(),
                purchase.getDueDate(),
                purchase.getSubtotal(),
                purchase.getTaxAmount(),
                purchase.getDiscountAmount(),
                purchase.getTotalAmount(),
                paid,
                outstanding,
                returned,
                purchase.getStatus().name(),
                purchase.getNotes(),
                items
        );
    }
}
