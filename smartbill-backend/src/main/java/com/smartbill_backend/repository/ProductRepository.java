
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Product;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // Get all active products for a business
    List<Product> findByBusinessIdAndActiveTrue(Long businessId);

    // Get product by ID within the selected business
    Optional<Product> findByIdAndBusinessIdAndActiveTrue(
            Long id,
            Long businessId
    );

    // Check duplicate active SKU
    boolean existsBySkuAndBusinessIdAndActiveTrue(
            String sku,
            Long businessId
    );

    // Check duplicate active SKU excluding current product
    boolean existsBySkuAndBusinessIdAndIdNotAndActiveTrue(
            String sku,
            Long businessId,
            Long id
    );

    // Check duplicate active barcode
    boolean existsByBarcodeAndBusinessIdAndActiveTrue(
            String barcode,
            Long businessId
    );

    // Check duplicate active barcode excluding current product
    boolean existsByBarcodeAndBusinessIdAndIdNotAndActiveTrue(
            String barcode,
            Long businessId,
            Long id
    );

    // Count active products for dashboard
    long countByBusinessIdAndActiveTrue(Long businessId);

    // Lock active product row during stock operations
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Product p
            WHERE p.id = :id
              AND p.business.id = :businessId
              AND p.active = true
            """)
    Optional<Product> findByIdAndBusinessIdForUpdate(
            @Param("id") Long id,
            @Param("businessId") Long businessId
    );
}
