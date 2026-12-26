
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Supplier;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    // Get all suppliers belonging to a business
    List<Supplier> findByBusiness_Id(Long businessId);

    // Get suppliers ordered by name
    List<Supplier> findByBusiness_IdOrderByNameAsc(Long businessId);

    // Get active suppliers
    List<Supplier> findByBusiness_IdAndActiveTrueOrderByNameAsc(
            Long businessId
    );

    // Find supplier by ID and business
    Optional<Supplier> findByIdAndBusiness_Id(
            Long supplierId,
            Long businessId
    );

    // Find active supplier by ID and business
    Optional<Supplier> findByIdAndBusiness_IdAndActiveTrue(
            Long supplierId,
            Long businessId
    );

    // Check supplier ownership
    boolean existsByIdAndBusiness_Id(
            Long supplierId,
            Long businessId
    );

    // Check duplicate active supplier name
    boolean existsByNameIgnoreCaseAndBusiness_IdAndActiveTrue(
            String name,
            Long businessId
    );

    // Search suppliers by name
    List<Supplier> findByBusiness_IdAndNameContainingIgnoreCase(
            Long businessId,
            String name
    );

    // Search active suppliers by name
    List<Supplier> findByBusiness_IdAndActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(
            Long businessId,
            String name
    );

    // Paginated supplier list
    Page<Supplier> findByBusiness_IdAndActiveTrue(
            Long businessId,
            Pageable pageable
    );

    // Paginated supplier search
    Page<Supplier> findByBusiness_IdAndActiveTrueAndNameContainingIgnoreCase(
            Long businessId,
            String name,
            Pageable pageable
    );

    // Find supplier with write lock
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM Supplier s
            WHERE s.id = :supplierId
            AND s.business.id = :businessId
            """)
    Optional<Supplier> findByIdAndBusinessIdForUpdate(
            @Param("supplierId") Long supplierId,
            @Param("businessId") Long businessId
    );

    // Check duplicate GST number within a business
    boolean existsByBusiness_IdAndGstNumberIgnoreCaseAndActiveTrue(
            Long businessId,
            String gstNumber
    );

    // Check duplicate email within a business
    boolean existsByBusiness_IdAndEmailIgnoreCaseAndActiveTrue(
            Long businessId,
            String email
    );
}
