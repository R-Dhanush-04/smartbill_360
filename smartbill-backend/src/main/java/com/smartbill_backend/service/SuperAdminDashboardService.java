
package com.smartbill_backend.service;

import com.smartbill_backend.dto.SuperAdminDashboardResponse;
import com.smartbill_backend.entity.PlatformRole;
import com.smartbill_backend.entity.SubscriptionPaymentStatus;
import com.smartbill_backend.entity.SubscriptionStatus;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.BusinessSubscriptionRepository;
import com.smartbill_backend.repository.SubscriptionPaymentRepository;
import com.smartbill_backend.repository.UserRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SuperAdminDashboardService {

    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final BusinessSubscriptionRepository subscriptionRepository;
    private final SubscriptionPaymentRepository paymentRepository;

    public SuperAdminDashboardService(
            BusinessRepository businessRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            BusinessSubscriptionRepository subscriptionRepository,
            SubscriptionPaymentRepository paymentRepository
    ) {
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public SuperAdminDashboardResponse getDashboard() {

        // Business statistics
        long totalBusinesses = businessRepository.count();
        long activeBusinesses = businessRepository.countByActiveTrue();
        long inactiveBusinesses = businessRepository.countByActiveFalse();

        // Normal user statistics (Super Admin excluded)
        long totalUsers = userRepository.countByPlatformRole(
                PlatformRole.USER
        );

        long activeUsers = userRepository.countByActiveTrueAndPlatformRole(
                PlatformRole.USER
        );

        long inactiveUsers = userRepository.countByActiveFalseAndPlatformRole(
                PlatformRole.USER
        );

        // Branch statistics
        long totalBranches = branchRepository.count();
        long activeBranches = branchRepository.countByActiveTrue();
        long inactiveBranches = branchRepository.countByActiveFalse();

        // Subscription statistics
        long pendingSubscriptions = subscriptionRepository.countByStatus(
                SubscriptionStatus.PENDING
        );

        long activeSubscriptions = subscriptionRepository.countByStatus(
                SubscriptionStatus.ACTIVE
        );

        long pastDueSubscriptions = subscriptionRepository.countByStatus(
                SubscriptionStatus.PAST_DUE
        );

        long cancelledSubscriptions = subscriptionRepository.countByStatus(
                SubscriptionStatus.CANCELLED
        );

        long expiredSubscriptions = subscriptionRepository.countByStatus(
                SubscriptionStatus.EXPIRED
        );

        // Successful subscription payments
        long successfulPayments = paymentRepository.countByPaymentStatus(
                SubscriptionPaymentStatus.SUCCESS
        );

        BigDecimal totalRevenue = paymentRepository.sumAmountByPaymentStatus(
                SubscriptionPaymentStatus.SUCCESS
        );

        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        // Recent businesses
        List<SuperAdminDashboardResponse.RecentBusiness> recentBusinesses =
                businessRepository.findAll(
                                PageRequest.of(
                                        0,
                                        10,
                                        Sort.by(Sort.Direction.DESC, "createdAt")
                                )
                        ).getContent()
                        .stream()
                        .map(business ->
                                new SuperAdminDashboardResponse.RecentBusiness(
                                        business.getId(),
                                        business.getName(),
                                        Boolean.TRUE.equals(business.getActive()),
                                        business.getCreatedAt()
                                )
                        )
                        .toList();

        // Recent subscriptions
        List<SuperAdminDashboardResponse.RecentSubscription> recentSubscriptions =
                subscriptionRepository.findTop10ByOrderByCreatedAtDesc()
                        .stream()
                        .map(subscription ->
                                new SuperAdminDashboardResponse.RecentSubscription(
                                        subscription.getId(),
                                        subscription.getBusiness().getName(),
                                        subscription.getPlan().getName(),
                                        subscription.getStatus().name(),
                                        subscription.getCreatedAt()
                                )
                        )
                        .toList();

        // Recent payments
        List<SuperAdminDashboardResponse.RecentPayment> recentPayments =
                paymentRepository.findTop10ByOrderByCreatedAtDesc()
                        .stream()
                        .map(payment ->
                                new SuperAdminDashboardResponse.RecentPayment(
                                        payment.getId(),
                                        payment.getAmount(),
                                        payment.getCurrency(),
                                        payment.getPaymentStatus().name(),
                                        payment.getCreatedAt(),
                                        payment.getPaidAt()
                                )
                        )
                        .toList();

        return new SuperAdminDashboardResponse(
                totalBusinesses,
                activeBusinesses,
                inactiveBusinesses,

                totalUsers,
                activeUsers,
                inactiveUsers,

                totalBranches,
                activeBranches,
                inactiveBranches,

                pendingSubscriptions,
                activeSubscriptions,
                pastDueSubscriptions,
                cancelledSubscriptions,
                expiredSubscriptions,

                successfulPayments,
                totalRevenue,

                recentBusinesses,
                recentSubscriptions,
                recentPayments
        );
    }
}
