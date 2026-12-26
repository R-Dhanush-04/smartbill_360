
package com.smartbill_backend.service;

import com.smartbill_backend.dto.*;
import com.smartbill_backend.entity.*;
import com.smartbill_backend.repository.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
public class SubscriptionService {

    private static final ZoneId PROJECT_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final CashfreeSubscriptionService cashfreeSubscriptionService;
    private final SubscriptionPlanRepository planRepository;
    private final BusinessSubscriptionRepository subscriptionRepository;
    private final BusinessMembershipRepository membershipRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final SubscriptionPaymentRepository paymentRepository;

    @Value("${cashfree.subscription-return-url}")
    private String returnUrl;

    public SubscriptionService(
            CashfreeSubscriptionService cashfreeSubscriptionService,
            SubscriptionPlanRepository planRepository,
            BusinessSubscriptionRepository subscriptionRepository,
            BusinessMembershipRepository membershipRepository,
            BusinessRepository businessRepository,
            UserRepository userRepository,
            SubscriptionPaymentRepository paymentRepository) {

        this.cashfreeSubscriptionService = cashfreeSubscriptionService;
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.membershipRepository = membershipRepository;
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
    }

    // Get all active subscription plans.
    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponse> getActivePlans() {

        return planRepository.findByActiveTrueOrderByPriceAsc()
                .stream()
                .map(SubscriptionPlanResponse::new)
                .toList();
    }

    // Automatically expire subscriptions after end date.
    @Scheduled(
            cron = "${smartbill.subscription.expiry-cron:0 */15 * * * *}",
            zone = "Asia/Kolkata"
    )
    @Transactional
    public void expireActiveSubscriptions() {

        LocalDateTime now = LocalDateTime.now(PROJECT_ZONE);

        List<BusinessSubscription> expiredSubscriptions =
                subscriptionRepository.findByStatusInAndEndDateBefore(
                        List.of(
                                SubscriptionStatus.ACTIVE,
                                SubscriptionStatus.PAST_DUE
                        ),
                        now
                );

        for (BusinessSubscription subscription : expiredSubscriptions) {
            subscription.setStatus(SubscriptionStatus.EXPIRED);
            subscription.setAutoRenew(false);
        }

        if (!expiredSubscriptions.isEmpty()) {
            subscriptionRepository.saveAll(expiredSubscriptions);
        }
    }

    // Create a new subscription and initiate Cashfree checkout.
    @Transactional
    public SubscriptionCheckoutResponse createSubscription(
            Long userId,
            Long businessId,
            CreateSubscriptionRequest request) {

        // Validate request.
        if (userId == null || userId <= 0
                || businessId == null || businessId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid user or business"
            );
        }

        if (request == null
                || request.getPlanId() == null
                || request.getPlanId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid subscription plan is required"
            );
        }

        // Validate active business membership.
        BusinessMembership membership = membershipRepository
                .findByUser_IdAndBusiness_IdAndActiveTrue(userId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active business membership required"
                ));

        // Only OWNER can purchase a subscription.
        if (membership.getRole() != BusinessRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only business owner can purchase a subscription"
            );
        }

        // Lock business row to prevent concurrent subscription creation.
        subscriptionRepository.lockBusinessForSubscription(businessId);

        Business business = businessRepository.findById(businessId)
                .filter(b -> Boolean.TRUE.equals(b.getActive()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active business not found"
                ));

        User user = userRepository.findById(userId)
                .filter(u -> Boolean.TRUE.equals(u.getActive()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active user not found"
                ));

        SubscriptionPlan plan = planRepository.findById(request.getPlanId())
                .filter(p -> Boolean.TRUE.equals(p.getActive()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active subscription plan not found"
                ));

        // Validate plan configuration.
        if (plan.getPrice() == null
                || plan.getPrice().signum() <= 0
                || plan.getDurationDays() == null
                || plan.getDurationDays() <= 0
                || plan.getBillingCycle() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subscription plan configuration is invalid"
            );
        }

        // Validate customer phone.
        if (request.getCustomerPhone() == null
                || !request.getCustomerPhone().matches("^[6-9][0-9]{9}$")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid customer phone number is required"
            );
        }

        // Check latest subscription after acquiring the business lock.
        BusinessSubscription latest = subscriptionRepository
                .findFirstByBusiness_IdOrderByCreatedAtDesc(businessId)
                .orElse(null);

        if (latest != null
                && (latest.getStatus() == SubscriptionStatus.PENDING
                || latest.getStatus() == SubscriptionStatus.ACTIVE
                || latest.getStatus() == SubscriptionStatus.PAST_DUE)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An existing subscription must be resolved before purchasing another"
            );
        }

        String intervalType = switch (plan.getBillingCycle()) {
            case MONTHLY -> "MONTH";
            case YEARLY -> "YEAR";
        };

        String merchantSubscriptionId =
                "SB-" + UUID.randomUUID().toString().replace("-", "");

        // Save local subscription before initiating checkout.
        BusinessSubscription subscription = new BusinessSubscription();

        subscription.setBusiness(business);
        subscription.setPlan(plan);
        subscription.setStatus(SubscriptionStatus.PENDING);
        subscription.setMerchantSubscriptionId(merchantSubscriptionId);
        subscription.setAutoRenew(true);

        subscription = subscriptionRepository.save(subscription);

        CashfreeSubscriptionRequest cashfreeRequest =
                new CashfreeSubscriptionRequest(
                        merchantSubscriptionId,
                        new CashfreeSubscriptionRequest.CustomerDetails(
                                user.getName(),
                                user.getEmail(),
                                request.getCustomerPhone()
                        ),
                        new CashfreeSubscriptionRequest.PlanDetails(
                                plan.getName(),
                                plan.getPrice(),
                                plan.getPrice(),
                                0,
                                intervalType,
                                plan.getDescription()
                        ),
                        null,
                        new CashfreeSubscriptionRequest.SubscriptionMeta(
                                returnUrl,
                                null,
                                null
                        ),
                        null,
                        null
                );

        CashfreeSubscriptionResponse response =
                cashfreeSubscriptionService.createSubscription(cashfreeRequest);

        // Validate complete Cashfree response.
        if (response == null
                || !merchantSubscriptionId.equals(response.getSubscriptionId())
                || response.getCfSubscriptionId() == null
                || response.getCfSubscriptionId().isBlank()
                || response.getSubscriptionSessionId() == null
                || response.getSubscriptionSessionId().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Cashfree returned an invalid subscription response"
            );
        }

        // Save Cashfree's actual subscription ID.
        subscription.setCashfreeSubscriptionId(
                response.getCfSubscriptionId()
        );

        subscriptionRepository.save(subscription);

        return new SubscriptionCheckoutResponse(
                subscription.getId(),
                merchantSubscriptionId,
                response.getSubscriptionSessionId(),
                "PENDING"
        );
    }

    // Get the latest subscription for a business.
    @Transactional(readOnly = true)
    public BusinessSubscriptionResponse getCurrentSubscription(
            Long userId,
            Long businessId) {

        membershipRepository
                .findByUser_IdAndBusiness_IdAndActiveTrue(userId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active business membership required"
                ));

        BusinessSubscription subscription = subscriptionRepository
                .findFirstByBusiness_IdOrderByCreatedAtDesc(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription not found"
                ));

        return new BusinessSubscriptionResponse(subscription);
    }

    // Get complete subscription history for a business.
    @Transactional(readOnly = true)
    public List<BusinessSubscriptionResponse> getSubscriptionHistory(
            Long userId,
            Long businessId) {

        BusinessMembership membership = membershipRepository
                .findByUser_IdAndBusiness_IdAndActiveTrue(userId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active business membership required"
                ));

        if (membership.getRole() != BusinessRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only business owner can view subscription history"
            );
        }

        return subscriptionRepository
                .findByBusiness_IdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(BusinessSubscriptionResponse::new)
                .toList();
    }

    // Cancel current subscription.
    @Transactional
    public void cancelCurrentSubscription(Long userId, Long businessId) {

        BusinessMembership membership = membershipRepository
                .findByUser_IdAndBusiness_IdAndActiveTrue(userId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active business membership required"
                ));

        if (membership.getRole() != BusinessRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only business owner can cancel subscription"
            );
        }

        BusinessSubscription subscription = subscriptionRepository
                .findFirstByBusiness_IdOrderByCreatedAtDesc(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription not found"
                ));

        if (subscription.getStatus() == SubscriptionStatus.CANCELLED
                || subscription.getStatus() == SubscriptionStatus.EXPIRED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subscription is already cancelled or expired"
            );
        }

        if (subscription.getCashfreeSubscriptionId() == null
                || subscription.getCashfreeSubscriptionId().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cashfree subscription ID is not available"
            );
        }

        cashfreeSubscriptionService.cancelSubscription(
                subscription.getCashfreeSubscriptionId()
        );

        subscription.setAutoRenew(false);
        subscription.setCancelledAt(LocalDateTime.now(PROJECT_ZONE));

        subscriptionRepository.save(subscription);
    }

    // Get payment history for all subscriptions belonging to this business.
    @Transactional(readOnly = true)
    public List<SubscriptionPaymentResponse> getPaymentHistory(
            Long userId,
            Long businessId) {

        BusinessMembership membership = membershipRepository
                .findByUser_IdAndBusiness_IdAndActiveTrue(userId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active business membership required"
                ));

        if (membership.getRole() != BusinessRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only business owner can view subscription payment history"
            );
        }

        List<BusinessSubscription> subscriptions =
                subscriptionRepository.findByBusiness_IdOrderByCreatedAtDesc(
                        businessId
                );

        return subscriptions.stream()
                .flatMap(subscription ->
                        paymentRepository
                                .findBySubscription_IdOrderByCreatedAtDesc(
                                        subscription.getId()
                                )
                                .stream()
                )
                .sorted((a, b) ->
                        b.getCreatedAt().compareTo(a.getCreatedAt())
                )
                .map(SubscriptionPaymentResponse::from)
                .toList();
    }
}
