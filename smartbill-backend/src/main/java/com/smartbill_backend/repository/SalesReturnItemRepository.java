package com.smartbill_backend.repository;

import com.smartbill_backend.entity.SalesReturnItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalesReturnItemRepository
        extends JpaRepository<SalesReturnItem, Long> {

    @Query("""
            SELECT COALESCE(SUM(sri.quantity), 0)
            FROM SalesReturnItem sri
            WHERE sri.invoiceItem.id = :invoiceItemId
            """)
    Long getTotalReturnedQuantity(
            @Param("invoiceItemId") Long invoiceItemId
    );

    @Query("""
            SELECT COALESCE(SUM(sri.refundAmount), 0)
            FROM SalesReturnItem sri
            WHERE sri.invoiceItem.invoice.id = :invoiceId
            """)
    java.math.BigDecimal getTotalRefundAmountByInvoice(
            @Param("invoiceId") Long invoiceId
    );
    @Query("""
        SELECT COALESCE(SUM(sri.refundAmount), 0)
        FROM SalesReturnItem sri
        WHERE sri.invoiceItem.id = :invoiceItemId
        """)
    java.math.BigDecimal getTotalRefundAmountByInvoiceItem(
            @Param("invoiceItemId") Long invoiceItemId
    );
}