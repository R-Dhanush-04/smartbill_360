
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.StockTransfer;
import com.smartbill_backend.entity.StockTransferStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StockTransferRepository
        extends JpaRepository<StockTransfer, Long> {

    boolean existsByBusiness_IdAndTransferNumber(
            Long businessId,
            String transferNumber
    );

    Optional<StockTransfer> findByIdAndBusiness_Id(
            Long transferId,
            Long businessId
    );

    Page<StockTransfer> findByBusiness_IdOrderByRequestedAtDesc(
            Long businessId,
            Pageable pageable
    );

    Page<StockTransfer> findByBusiness_IdAndStatusOrderByRequestedAtDesc(
            Long businessId,
            StockTransferStatus status,
            Pageable pageable
    );

    Page<StockTransfer> findByBusiness_IdAndSourceBranch_IdOrderByRequestedAtDesc(
            Long businessId,
            Long branchId,
            Pageable pageable
    );

    Page<StockTransfer> findByBusiness_IdAndDestinationBranch_IdOrderByRequestedAtDesc(
            Long businessId,
            Long branchId,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT st
            FROM StockTransfer st
            WHERE st.id = :transferId
            AND st.business.id = :businessId
            """)
    Optional<StockTransfer> findByIdAndBusinessForUpdate(
            @Param("transferId") Long transferId,
            @Param("businessId") Long businessId
    );
}
