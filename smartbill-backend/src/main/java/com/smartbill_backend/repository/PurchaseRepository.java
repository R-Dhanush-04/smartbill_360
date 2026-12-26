
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Purchase;
import com.smartbill_backend.entity.PurchaseStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseRepository
        extends JpaRepository<Purchase, Long> {

    // GET ALL PURCHASES FOR A BUSINESS

    List<Purchase> findByBusiness_IdOrderByPurchaseDateDesc(
            Long businessId
    );

    // GET PURCHASE BY ID AND BUSINESS

    Optional<Purchase> findByIdAndBusiness_Id(
            Long purchaseId,
            Long businessId
    );

    // CHECK DUPLICATE PURCHASE NUMBER

    boolean existsByBusiness_IdAndPurchaseNumber(
            Long businessId,
            String purchaseNumber
    );

    // GET PURCHASES BY STATUS

    List<Purchase> findByBusiness_IdAndStatusOrderByPurchaseDateDesc(
            Long businessId,
            PurchaseStatus status
    );

    // LOCK PURCHASE FOR UPDATE

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Purchase p
            WHERE p.id = :purchaseId
              AND p.business.id = :businessId
            """)
    Optional<Purchase> findByIdAndBusinessIdForUpdate(
            @Param("purchaseId") Long purchaseId,
            @Param("businessId") Long businessId
    );

    // GET PURCHASES BY SUPPLIER

    List<Purchase> findByBusiness_IdAndSupplier_IdOrderByPurchaseDateDesc(
            Long businessId,
            Long supplierId
    );

    // GET PURCHASES BY BRANCH

    List<Purchase> findByBusiness_IdAndBranch_IdOrderByPurchaseDateDesc(
            Long businessId,
            Long branchId
    );

    // GET PURCHASES BY BUSINESS AND BRANCH AND STATUS

    List<Purchase> findByBusiness_IdAndBranch_IdAndStatusOrderByPurchaseDateDesc(
            Long businessId,
            Long branchId,
            PurchaseStatus status
    );
}
