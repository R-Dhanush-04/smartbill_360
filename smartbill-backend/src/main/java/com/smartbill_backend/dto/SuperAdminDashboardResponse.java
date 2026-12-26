
package com.smartbill_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SuperAdminDashboardResponse(

        long totalBusinesses,
        long activeBusinesses,
        long inactiveBusinesses,
        long totalUsers,
        long activeUsers,
        long inactiveUsers,
        long totalBranches,
        long activeBranches,
        long inactiveBranches,
        long pendingSubscriptions,
        long activeSubscriptions,
        long pastDueSubscriptions,
        long cancelledSubscriptions,
        long expiredSubscriptions,

        long successfulPayments,
        BigDecimal totalSubscriptionRevenue,

        List<RecentBusiness> recentBusinesses,
        List<RecentSubscription> recentSubscriptions,
        List<RecentPayment> recentPayments

) {

    public record RecentBusiness(
            Long id,
            String name,
            boolean active,
            LocalDateTime createdAt
    ) {}

    public record RecentSubscription(
            Long id,
            String businessName,
            String planName,
            String status,
            LocalDateTime createdAt
    ) {}

    public record RecentPayment(
            Long id,
            BigDecimal amount,
            String currency,
            String paymentStatus,
            LocalDateTime createdAt,
            LocalDateTime paidAt
    ) {}
}
