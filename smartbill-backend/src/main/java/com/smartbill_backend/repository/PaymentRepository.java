
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Payment;
import com.smartbill_backend.entity.PaymentStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Get all payments of a business
    List<Payment> findByBusinessIdOrderByCreatedAtDesc(
            Long businessId
    );

    // Get payments of a particular invoice
    List<Payment> findByInvoiceIdAndBusinessIdOrderByCreatedAtDesc(
            Long invoiceId,
            Long businessId
    );

    // Find payment using ID and business ID
    Optional<Payment> findByIdAndBusinessId(
            Long id,
            Long businessId
    );

    Optional<Payment> findByBusiness_IdAndTransactionReference(
            Long businessId,
            String transactionReference
    );


    // Find Cashfree order
    Optional<Payment> findByGatewayOrderIdAndBusinessId(
            String gatewayOrderId,
            Long businessId
    );

    // Find payment using idempotency key
    Optional<Payment> findByIdempotencyKeyAndBusinessId(
            String idempotencyKey,
            Long businessId
    );

    // Count payments by status
    long countByBusinessIdAndPaymentStatus(
            Long businessId,
            PaymentStatus paymentStatus
    );

    // Get invoice payments by status
    List<Payment> findByInvoiceIdAndBusinessIdAndPaymentStatus(
            Long invoiceId,
            Long businessId,
            PaymentStatus paymentStatus
    );

    // Calculate total payment amount by status
    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.id = :invoiceId
              AND p.business.id = :businessId
              AND p.paymentStatus = :status
            """)
    BigDecimal getTotalPaidAmount(
            @Param("invoiceId") Long invoiceId,
            @Param("businessId") Long businessId,
            @Param("status") PaymentStatus status
    );

    // Lock payment while processing Cashfree callback
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Payment p
            WHERE p.gatewayOrderId = :gatewayOrderId
            """)
    Optional<Payment> findByGatewayOrderIdForUpdate(
            @Param("gatewayOrderId") String gatewayOrderId
    );

    // Lock payment using ID and business ID
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Payment p
            WHERE p.id = :paymentId
              AND p.business.id = :businessId
            """)
    Optional<Payment> findByIdAndBusinessIdForUpdate(
            @Param("paymentId") Long paymentId,
            @Param("businessId") Long businessId
    );

    // Calculate pending payment amount
    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.id = :invoiceId
              AND p.business.id = :businessId
              AND p.paymentStatus = :status
            """)
    BigDecimal getTotalPendingAmount(
            @Param("invoiceId") Long invoiceId,
            @Param("businessId") Long businessId,
            @Param("status") PaymentStatus status
    );

    // Check duplicate transaction reference
    boolean existsByBusiness_IdAndTransactionReference(
            Long businessId,
            String transactionReference
    );
}
