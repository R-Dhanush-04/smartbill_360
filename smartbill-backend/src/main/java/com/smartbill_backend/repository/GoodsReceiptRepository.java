
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.GoodsReceipt;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GoodsReceiptRepository
        extends JpaRepository<GoodsReceipt, Long> {

    boolean existsByBusiness_IdAndReceiptNumber(
            Long businessId,
            String receiptNumber
    );

    List<GoodsReceipt> findByBusiness_IdOrderByReceivedAtDesc(
            Long businessId
    );

    List<GoodsReceipt> findByBusiness_IdAndPurchase_IdOrderByReceivedAtDesc(
            Long businessId,
            Long purchaseId
    );

    Optional<GoodsReceipt> findByIdAndBusiness_Id(
            Long id,
            Long businessId
    );
}
