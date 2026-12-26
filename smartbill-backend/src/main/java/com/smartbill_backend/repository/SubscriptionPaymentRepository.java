
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.SubscriptionPayment;
import com.smartbill_backend.entity.SubscriptionPaymentStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SubscriptionPaymentRepository
        extends JpaRepository<SubscriptionPayment, Long> {

    boolean existsByProviderPaymentId(String providerPaymentId);

    Optional<SubscriptionPayment> findByProviderPaymentId(
            String providerPaymentId
    );

    List<SubscriptionPayment> findBySubscription_IdOrderByCreatedAtDesc(
            Long subscriptionId
    );

    long countByPaymentStatus(
            SubscriptionPaymentStatus paymentStatus
    );

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM SubscriptionPayment p
            WHERE p.paymentStatus = :status
            """)
    BigDecimal sumAmountByPaymentStatus(
            @Param("status") SubscriptionPaymentStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM SubscriptionPayment p
            WHERE p.providerPaymentId = :providerPaymentId
            """)
    Optional<SubscriptionPayment> findByProviderPaymentIdForUpdate(
            @Param("providerPaymentId") String providerPaymentId
    );

    List<SubscriptionPayment> findTop10ByOrderByCreatedAtDesc();

    // Super Admin payment listing with filters
    @Query(
            value = """
                    SELECT p
                    FROM SubscriptionPayment p
                    JOIN p.subscription s
                    JOIN s.business b
                    JOIN s.plan sp
                    WHERE (:status IS NULL OR p.paymentStatus = :status)
                    AND (
                        :search IS NULL
                        OR LOWER(p.providerPaymentId) LIKE LOWER(CONCAT('%', :search, '%'))
                        OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%'))
                        OR LOWER(sp.name) LIKE LOWER(CONCAT('%', :search, '%'))
                    )
                    AND (:fromDate IS NULL OR p.createdAt >= :fromDate)
                    AND (:toDate IS NULL OR p.createdAt <= :toDate)
                    """,
            countQuery = """
                    SELECT COUNT(p)
                    FROM SubscriptionPayment p
                    JOIN p.subscription s
                    JOIN s.business b
                    JOIN s.plan sp
                    WHERE (:status IS NULL OR p.paymentStatus = :status)
                    AND (
                        :search IS NULL
                        OR LOWER(p.providerPaymentId) LIKE LOWER(CONCAT('%', :search, '%'))
                        OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%'))
                        OR LOWER(sp.name) LIKE LOWER(CONCAT('%', :search, '%'))
                    )
                    AND (:fromDate IS NULL OR p.createdAt >= :fromDate)
                    AND (:toDate IS NULL OR p.createdAt <= :toDate)
                    """
    )
    Page<SubscriptionPayment> findPlatformPayments(
            @Param("status") SubscriptionPaymentStatus status,
            @Param("search") String search,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );
}
