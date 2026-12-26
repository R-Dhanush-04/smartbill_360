
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.BillingCycle;
import com.smartbill_backend.entity.SubscriptionPlan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionPlanRepository
        extends JpaRepository<SubscriptionPlan, Long> {

    Optional<SubscriptionPlan> findByCodeIgnoreCaseAndBillingCycle(
            String code,
            BillingCycle billingCycle
    );

    boolean existsByCodeIgnoreCaseAndBillingCycle(
            String code,
            BillingCycle billingCycle
    );

    List<SubscriptionPlan> findByActiveTrueOrderByPriceAsc();

    List<SubscriptionPlan> findByActiveTrueAndBillingCycleOrderByPriceAsc(
            BillingCycle billingCycle
    );
}
