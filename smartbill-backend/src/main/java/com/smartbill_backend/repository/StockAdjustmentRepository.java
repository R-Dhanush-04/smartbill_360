
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.StockAdjustment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface StockAdjustmentRepository
        extends JpaRepository<StockAdjustment, Long> {

    // Get all adjustments for a business
    List<StockAdjustment> findByBusiness_IdOrderByCreatedAtDesc(
            Long businessId
    );

    // Get paginated adjustments
    Page<StockAdjustment> findByBusiness_IdOrderByCreatedAtDesc(
            Long businessId,
            Pageable pageable
    );

    // Get single adjustment by business
    Optional<StockAdjustment> findByIdAndBusiness_Id(
            Long id,
            Long businessId
    );

    // Get adjustments by product
    List<StockAdjustment> findByBusiness_IdAndProduct_IdOrderByCreatedAtDesc(
            Long businessId,
            Long productId
    );

    // Get adjustments by branch
    List<StockAdjustment> findByBusiness_IdAndBranch_IdOrderByCreatedAtDesc(
            Long businessId,
            Long branchId
    );

    // Get adjustments between dates
    List<StockAdjustment>
    findByBusiness_IdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long businessId,
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    // Get adjustments by branch and product
    List<StockAdjustment>
    findByBusiness_IdAndBranch_IdAndProduct_IdOrderByCreatedAtDesc(
            Long businessId,
            Long branchId,
            Long productId
    );
}
