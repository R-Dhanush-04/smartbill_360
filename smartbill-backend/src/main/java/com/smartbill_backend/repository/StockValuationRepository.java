
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.StockValuation;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StockValuationRepository
        extends JpaRepository<StockValuation, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT sv
            FROM StockValuation sv
            WHERE sv.business.id = :businessId
              AND sv.branch.id = :branchId
              AND sv.product.id = :productId
            """)
    Optional<StockValuation> findForUpdate(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId,
            @Param("productId") Long productId
    );

    Optional<StockValuation>
    findByBusiness_IdAndBranch_IdAndProduct_Id(
            Long businessId,
            Long branchId,
            Long productId
    );

    List<StockValuation>
    findByBusiness_IdOrderByUpdatedAtDesc(Long businessId);

    List<StockValuation>
    findByBusiness_IdAndBranch_IdOrderByUpdatedAtDesc(
            Long businessId,
            Long branchId
    );
}
