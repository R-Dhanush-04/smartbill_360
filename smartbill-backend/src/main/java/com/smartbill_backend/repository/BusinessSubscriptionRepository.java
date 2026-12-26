
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.BusinessSubscription;
import com.smartbill_backend.entity.SubscriptionStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BusinessSubscriptionRepository
        extends JpaRepository<BusinessSubscription, Long> {

    Optional<BusinessSubscription>
    findFirstByBusiness_IdOrderByCreatedAtDesc(Long businessId);

    List<BusinessSubscription>
    findByBusiness_IdOrderByCreatedAtDesc(Long businessId);

    List<BusinessSubscription> findByStatusInAndEndDateBefore(
            List<SubscriptionStatus> statuses,
            LocalDateTime dateTime
    );

    Optional<BusinessSubscription>
    findByMerchantSubscriptionId(String merchantSubscriptionId);

    Optional<BusinessSubscription>
    findByCashfreeSubscriptionId(String cashfreeSubscriptionId);

    boolean existsByBusiness_IdAndStatusIn(
            Long businessId,
            List<SubscriptionStatus> statuses
    );

    List<BusinessSubscription>
    findByStatusAndNextBillingDateLessThanEqual(
            SubscriptionStatus status,
            LocalDateTime dateTime
    );

    Page<BusinessSubscription>
    findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(SubscriptionStatus status);

    List<BusinessSubscription>
    findTop10ByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM BusinessSubscription s
            WHERE s.id = :subscriptionId
            """)
    Optional<BusinessSubscription> findByIdForUpdate(
            @Param("subscriptionId") Long subscriptionId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM BusinessSubscription s
            WHERE s.business.id = :businessId
            ORDER BY s.createdAt DESC, s.id DESC
            """)
    List<BusinessSubscription> findLatestSubscriptionForUpdate(
            @Param("businessId") Long businessId,
            Pageable pageable
    );

    // Lock a business row before checking/creating a subscription.
    // This serializes subscription creation for the same business.
    @Query(
            value = """
                    SELECT id
                    FROM businesses
                    WHERE id = :businessId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<Long> lockBusinessForSubscription(
            @Param("businessId") Long businessId
    );
}
