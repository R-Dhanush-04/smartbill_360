package com.smartbill_backend.repository;

import com.smartbill_backend.entity.PurchaseReturnItem;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface PurchaseReturnItemRepository
        extends JpaRepository<PurchaseReturnItem, Long> {

    @Query("""
            SELECT COALESCE(SUM(ri.quantity), 0)
            FROM PurchaseReturnItem ri
            WHERE ri.purchaseItem.id = :purchaseItemId
            """)
    BigDecimal getTotalReturnedQuantity(
            @Param("purchaseItemId") Long purchaseItemId
    );

    @Query("""
            SELECT COALESCE(SUM(ri.totalAmount), 0)
            FROM PurchaseReturnItem ri
            WHERE ri.purchaseItem.id = :purchaseItemId
            """)
    BigDecimal getTotalReturnedAmount(
            @Param("purchaseItemId") Long purchaseItemId
    );
}