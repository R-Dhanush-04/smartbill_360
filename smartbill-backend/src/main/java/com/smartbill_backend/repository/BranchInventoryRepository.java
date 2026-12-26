
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.BranchInventory;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BranchInventoryRepository
        extends JpaRepository<BranchInventory, Long> {

    // FIND INVENTORY BY BUSINESS, BRANCH AND PRODUCT

    Optional<BranchInventory> findByBusiness_IdAndBranch_IdAndProduct_Id(
            Long businessId,
            Long branchId,
            Long productId
    );

    // GET ALL PRODUCTS IN A BRANCH

    List<BranchInventory> findByBusiness_IdAndBranch_IdOrderByProduct_NameAsc(
            Long businessId,
            Long branchId
    );

    // GET PRODUCT STOCK ACROSS ALL BRANCHES

    List<BranchInventory> findByBusiness_IdAndProduct_Id(
            Long businessId,
            Long productId
    );

    // GET TOTAL STOCK ACROSS ALL BRANCHES

    @Query("""
            SELECT COALESCE(SUM(bi.quantity), 0)
            FROM BranchInventory bi
            WHERE bi.business.id = :businessId
              AND bi.product.id = :productId
            """)
    Long getTotalStockByBusinessAndProduct(
            @Param("businessId") Long businessId,
            @Param("productId") Long productId
    );

    // LOCK EXISTING INVENTORY ROW FOR STOCK UPDATES

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT bi
            FROM BranchInventory bi
            WHERE bi.business.id = :businessId
              AND bi.branch.id = :branchId
              AND bi.product.id = :productId
            """)
    Optional<BranchInventory> findForUpdate(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId,
            @Param("productId") Long productId
    );

    // GET INVENTORY FOR BUSINESS ANALYTICS

    @Query("""
            SELECT bi
            FROM BranchInventory bi
            JOIN FETCH bi.branch b
            JOIN FETCH bi.product p
            WHERE bi.business.id = :businessId
              AND (:branchId IS NULL OR b.id = :branchId)
            ORDER BY b.name ASC, p.name ASC
            """)
    List<BranchInventory> findInventoryForAnalytics(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId
    );

    // GET ALL INVENTORY FOR A BUSINESS

    List<BranchInventory> findByBusiness_Id(Long businessId);

    // CHECK WHETHER INVENTORY EXISTS

    boolean existsByBusiness_IdAndBranch_IdAndProduct_Id(
            Long businessId,
            Long branchId,
            Long productId
    );
    // GET LOW STOCK INVENTORY FOR A BRANCH

    @Query("""
        SELECT bi
        FROM BranchInventory bi
        JOIN FETCH bi.branch b
        JOIN FETCH bi.product p
        WHERE bi.business.id = :businessId
          AND b.id = :branchId
          AND bi.quantity <= bi.minimumStock
        ORDER BY bi.quantity ASC
        """)
    List<BranchInventory> findLowStockInventory(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId
    );

    // SEARCH PRODUCTS FOR POS BY BARCODE, PRODUCT NAME OR SKU

    @Query("""
            SELECT bi
            FROM BranchInventory bi
            JOIN FETCH bi.product p
            WHERE bi.business.id = :businessId
              AND bi.branch.id = :branchId
              AND p.active = true
              AND (
                    :search IS NULL
                    OR TRIM(:search) = ''
                    OR LOWER(p.barcode) = LOWER(:search)
                    OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            ORDER BY
                CASE
                    WHEN LOWER(p.barcode) = LOWER(:search) THEN 0
                    ELSE 1
                END,
                p.name ASC
            """)
    List<BranchInventory> searchPosProducts(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId,
            @Param("search") String search
    );

}
