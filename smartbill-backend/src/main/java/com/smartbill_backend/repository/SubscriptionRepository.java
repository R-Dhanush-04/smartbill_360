
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Subscription;
import com.smartbill_backend.entity.SubscriptionStatus;
import com.smartbill_backend.entity.SubscriptionPaymentStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository
        extends JpaRepository<Subscription, Long> {

    long countByStatus(SubscriptionStatus status);

    long countByPaymentStatus(
            SubscriptionPaymentStatus paymentStatus
    );

    @EntityGraph(attributePaths = {"business", "plan"})
    List<Subscription> findTop10ByOrderByCreatedAtDesc();

    long countByBusiness_Id(Long businessId);

    @EntityGraph(attributePaths = {"business", "plan"})
    List<Subscription> findByBusiness_IdOrderByCreatedAtDesc(
            Long businessId
    );

    // Get latest subscription of a business
    @EntityGraph(attributePaths = {"business", "plan"})
    Optional<Subscription> findFirstByBusiness_IdOrderByCreatedAtDesc(
            Long businessId
    );
}
