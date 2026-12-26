package com.smartbill_backend.repository;

import com.smartbill_backend.entity.StockReservation;
import com.smartbill_backend.entity.StockReservationStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface StockReservationRepository
        extends JpaRepository<StockReservation, Long> {

    @Query("""
            SELECT COALESCE(SUM(r.quantity), 0)
            FROM StockReservation r
            WHERE r.business.id = :businessId
              AND r.branch.id = :branchId
              AND r.product.id = :productId
              AND r.status = :status
              AND r.expiresAt > :now
            """)
    Long getActiveReservedQuantity(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId,
            @Param("productId") Long productId,
            @Param("status") StockReservationStatus status,
            @Param("now") LocalDateTime now
    );

    Optional<StockReservation> findByIdAndBusiness_Id(
            Long id,
            Long businessId
    );

    List<StockReservation> findByBusiness_IdOrderByCreatedAtDesc(
            Long businessId
    );

    List<StockReservation>
    findByBusiness_IdAndProduct_IdOrderByCreatedAtDesc(
            Long businessId,
            Long productId
    );

    List<StockReservation>
    findByBusiness_IdAndBranch_IdOrderByCreatedAtDesc(
            Long businessId,
            Long branchId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM StockReservation r
            WHERE r.id = :id
              AND r.business.id = :businessId
            """)
    Optional<StockReservation> findForUpdate(
            @Param("id") Long id,
            @Param("businessId") Long businessId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM StockReservation r
        WHERE r.status = :status
          AND r.expiresAt <= :now
        """)
    List<StockReservation> findExpiredReservations(
            @Param("status") StockReservationStatus status,
            @Param("now") LocalDateTime now
    );
}