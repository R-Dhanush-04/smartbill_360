
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.StockTransferItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockTransferItemRepository
        extends JpaRepository<StockTransferItem, Long> {

    List<StockTransferItem> findByTransfer_IdOrderByIdAsc(
            Long transferId
    );

    boolean existsByTransfer_IdAndProduct_Id(
            Long transferId,
            Long productId
    );
}
