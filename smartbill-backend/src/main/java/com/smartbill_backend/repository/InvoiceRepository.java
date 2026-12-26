
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Invoice;
import com.smartbill_backend.entity.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    // Get all invoices for a business
    List<Invoice> findByBusinessIdOrderByCreatedAtDesc(
            Long businessId
    );

    // Get invoices created by a particular user
    List<Invoice> findByBusinessIdAndCreatedByIdOrderByCreatedAtDesc(
            Long businessId,
            Long userId
    );

    // Get invoice by ID within a business
    Optional<Invoice> findByIdAndBusinessId(
            Long id,
            Long businessId
    );

    // Count business invoices
    long countByBusinessId(Long businessId);

    // Get invoices branch-wise
    List<Invoice> findByBusinessIdAndBranchIdOrderByCreatedAtDesc(
            Long businessId,
            Long branchId
    );

    // Get invoices created by a user in a particular branch
    List<Invoice> findByBusinessIdAndBranchIdAndCreatedByIdOrderByCreatedAtDesc(
            Long businessId,
            Long branchId,
            Long userId
    );

    // Count invoices branch-wise
    long countByBusinessIdAndBranchId(
            Long businessId,
            Long branchId
    );

    // Filter invoices by payment status
    List<Invoice> findByBusinessIdAndPaymentStatusOrderByCreatedAtDesc(
            Long businessId,
            PaymentStatus paymentStatus
    );

    // Get invoices within a date range
    List<Invoice> findByBusinessIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            Long businessId,
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    // Get branch invoices within a date range
    List<Invoice> findByBusinessIdAndBranchIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            Long businessId,
            Long branchId,
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    // Calculate total invoice amount
    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.business.id = :businessId
            """)
    BigDecimal getTotalSalesByBusinessId(
            @Param("businessId") Long businessId
    );

    // Calculate branch-wise sales
    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.branch.id = :branchId
            """)
    BigDecimal getTotalSalesByBusinessAndBranch(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId
    );

    // Calculate total GST collected on invoices
    @Query("""
            SELECT COALESCE(SUM(i.totalGstAmount), 0)
            FROM Invoice i
            WHERE i.business.id = :businessId
            """)
    BigDecimal getTotalGstByBusinessId(
            @Param("businessId") Long businessId
    );

    // Calculate total outstanding amount
    @Query("""
            SELECT COALESCE(SUM(i.totalAmount - i.paidAmount), 0)
            FROM Invoice i
            WHERE i.business.id = :businessId
            """)
    BigDecimal getTotalOutstandingByBusinessId(
            @Param("businessId") Long businessId
    );

    // Daily sales report
    @Query(value = """
            SELECT
                DATE(created_at) AS salesDate,
                SUM(total_amount) AS totalSales,
                COUNT(id) AS invoiceCount
            FROM invoices
            WHERE business_id = :businessId
              AND created_at >= :startDate
              AND created_at < :endDate
            GROUP BY DATE(created_at)
            ORDER BY DATE(created_at)
            """, nativeQuery = true)
    List<DailySalesProjection> findDailySalesBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("businessId") Long businessId
    );

    // Lock invoice row while processing payment
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT i
            FROM Invoice i
            WHERE i.id = :invoiceId
              AND i.business.id = :businessId
            """)
    Optional<Invoice> findByIdAndBusinessIdForUpdate(
            @Param("invoiceId") Long invoiceId,
            @Param("businessId") Long businessId
    );

    // Branch-wise GST
    @Query("""
            SELECT COALESCE(SUM(i.totalGstAmount), 0)
            FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.branch.id = :branchId
            """)
    BigDecimal getTotalGstByBusinessAndBranch(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId
    );

    // Branch-wise outstanding
    @Query("""
            SELECT COALESCE(SUM(i.totalAmount - i.paidAmount), 0)
            FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.branch.id = :branchId
            """)
    BigDecimal getTotalOutstandingByBusinessAndBranch(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId
    );

    // Daily sales analytics with optional branch filter
    @Query(value = """
            SELECT
                DATE_FORMAT(created_at, '%Y-%m-%d') AS period,
                COALESCE(SUM(total_amount), 0) AS totalSales,
                COUNT(id) AS invoiceCount
            FROM invoices
            WHERE business_id = :businessId
              AND created_at >= :startDate
              AND created_at < :endDate
              AND (:branchId IS NULL OR branch_id = :branchId)
            GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d')
            ORDER BY DATE_FORMAT(created_at, '%Y-%m-%d')
            """, nativeQuery = true)
    List<SalesPeriodProjection> findDailySalesAnalytics(
            @Param("businessId") Long businessId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("branchId") Long branchId
    );

    // Monthly sales analytics with optional branch filter
    @Query(value = """
            SELECT
                DATE_FORMAT(created_at, '%Y-%m') AS period,
                COALESCE(SUM(total_amount), 0) AS totalSales,
                COUNT(id) AS invoiceCount
            FROM invoices
            WHERE business_id = :businessId
              AND YEAR(created_at) = :year
              AND (:branchId IS NULL OR branch_id = :branchId)
            GROUP BY DATE_FORMAT(created_at, '%Y-%m')
            ORDER BY DATE_FORMAT(created_at, '%Y-%m')
            """, nativeQuery = true)
    List<SalesPeriodProjection> findMonthlySalesAnalytics(
            @Param("businessId") Long businessId,
            @Param("year") int year,
            @Param("branchId") Long branchId
    );

    // Yearly sales analytics with optional branch filter
    @Query(value = """
            SELECT
                DATE_FORMAT(created_at, '%Y') AS period,
                COALESCE(SUM(total_amount), 0) AS totalSales,
                COUNT(id) AS invoiceCount
            FROM invoices
            WHERE business_id = :businessId
              AND YEAR(created_at) BETWEEN :startYear AND :endYear
              AND (:branchId IS NULL OR branch_id = :branchId)
            GROUP BY DATE_FORMAT(created_at, '%Y')
            ORDER BY DATE_FORMAT(created_at, '%Y')
            """, nativeQuery = true)
    List<SalesPeriodProjection> findYearlySalesAnalytics(
            @Param("businessId") Long businessId,
            @Param("startYear") int startYear,
            @Param("endYear") int endYear,
            @Param("branchId") Long branchId
    );

    // GST summary report
    @Query(value = """
            SELECT
                COUNT(i.id) AS invoiceCount,
                COALESCE(SUM(i.taxable_amount), 0) AS taxableValue,
                COALESCE(SUM(i.cgst_amount), 0) AS cgstAmount,
                COALESCE(SUM(i.sgst_amount), 0) AS sgstAmount,
                COALESCE(SUM(i.igst_amount), 0) AS igstAmount,
                COALESCE(SUM(i.total_gst_amount), 0) AS totalGstAmount,
                COALESCE(SUM(i.total_amount), 0) AS totalInvoiceValue
            FROM invoices i
            WHERE i.business_id = :businessId
              AND i.created_at >= :startDate
              AND i.created_at < :endDate
              AND (:branchId IS NULL OR i.branch_id = :branchId)
            """, nativeQuery = true)
    GstSummaryProjection getGstSummary(
            @Param("businessId") Long businessId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("branchId") Long branchId
    );
}
