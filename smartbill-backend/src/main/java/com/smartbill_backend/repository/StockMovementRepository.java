
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository
        extends JpaRepository<StockMovement, Long> {

    // All stock movements within a business
    List<StockMovement> findByProduct_Business_IdOrderByCreatedAtDesc(
            Long businessId
    );

    // Product-wise stock movements
    List<StockMovement>
    findByProduct_IdAndProduct_Business_IdOrderByCreatedAtDesc(
            Long productId,
            Long businessId
    );

    // Branch-wise stock movements
    List<StockMovement>
    findByBranch_IdAndProduct_Business_IdOrderByCreatedAtDesc(
            Long branchId,
            Long businessId
    );

    // Product + Branch-wise stock movements
    List<StockMovement>
    findByProduct_IdAndBranch_IdAndProduct_Business_IdOrderByCreatedAtDesc(
            Long productId,
            Long branchId,
            Long businessId
    );
}
