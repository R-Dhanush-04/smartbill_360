
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.InvoiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import com.smartbill_backend.repository.BestSellingProductProjection;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

import java.util.List;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, Long> {

    // Get invoice items by invoice ID
    List<InvoiceItem> findByInvoice_Id(Long invoiceId);

    @Query(value = """
        SELECT
            ii.product_id AS productId,
            ii.product_name AS productName,
            ii.product_sku AS productSku,
            SUM(ii.quantity) AS totalQuantitySold,
            SUM(ii.line_total) AS totalSales
        FROM invoice_items ii
        INNER JOIN invoices i ON i.id = ii.invoice_id
        WHERE i.business_id = :businessId
          AND i.created_at >= :startDate
          AND i.created_at < :endDate
          AND (:branchId IS NULL OR i.branch_id = :branchId)
        GROUP BY ii.product_id, ii.product_name, ii.product_sku
        ORDER BY totalQuantitySold DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<BestSellingProductProjection> findBestSellingProducts(
            @Param("businessId") Long businessId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("branchId") Long branchId,
            @Param("limit") int limit
    );

}
