
package com.smartbill_backend.service;

import com.smartbill_backend.entity.BillingCycle;
import com.smartbill_backend.entity.BusinessMembership;
import com.smartbill_backend.entity.BusinessSubscription;
import com.smartbill_backend.entity.CashfreeWebhookEvent;
import com.smartbill_backend.entity.NotificationType;
import com.smartbill_backend.entity.SubscriptionPayment;
import com.smartbill_backend.entity.SubscriptionPaymentStatus;
import com.smartbill_backend.entity.SubscriptionStatus;

import com.smartbill_backend.repository.BusinessMembershipRepository;
import com.smartbill_backend.repository.BusinessSubscriptionRepository;
import com.smartbill_backend.repository.CashfreeWebhookEventRepository;
import com.smartbill_backend.repository.SubscriptionPaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Service
public class CashfreeSubscriptionWebhookProcessor {

    private static final ZoneId APP_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final CashfreeSubscriptionWebhookParser parser;
    private final CashfreeSubscriptionService cashfreeService;
    private final BusinessSubscriptionRepository subscriptionRepository;
    private final CashfreeWebhookEventRepository eventRepository;
    private final SubscriptionPaymentRepository paymentRepository;
    private final CashfreeWebhookFailureService failureService;
    private final NotificationService notificationService;
    private final BusinessMembershipRepository membershipRepository;
    private final CashfreeWebhookTransactionWorker transactionWorker;

    public CashfreeSubscriptionWebhookProcessor(
            CashfreeSubscriptionWebhookParser parser,
            CashfreeSubscriptionService cashfreeService,
            BusinessSubscriptionRepository subscriptionRepository,
            CashfreeWebhookEventRepository eventRepository,
            SubscriptionPaymentRepository paymentRepository,
            CashfreeWebhookFailureService failureService,
            NotificationService notificationService,
            BusinessMembershipRepository membershipRepository,
            CashfreeWebhookTransactionWorker transactionWorker) {

        this.parser = parser;
        this.cashfreeService = cashfreeService;
        this.subscriptionRepository = subscriptionRepository;
        this.eventRepository = eventRepository;
        this.paymentRepository = paymentRepository;
        this.failureService = failureService;
        this.notificationService = notificationService;
        this.membershipRepository = membershipRepository;
        this.transactionWorker = transactionWorker;
    }

    public void process(CashfreeWebhookEvent event) {

        if (event == null || event.getId() == null) {
            throw new IllegalArgumentException(
                    "Invalid Cashfree webhook event"
            );
        }

        Long eventId = event.getId();

        try {

            transactionWorker.execute(
                    () -> processEvent(eventId)
            );

        } catch (RuntimeException exception) {

            try {
                failureService.markFailed(
                        eventId,
                        exception.getMessage()
                );

            } catch (RuntimeException failureException) {
                exception.addSuppressed(failureException);
            }

            throw exception;
        }
    }

    private void processEvent(Long eventId) {

        CashfreeWebhookEvent event = eventRepository
                .findByIdForUpdate(eventId)
                .orElseThrow(() -> new IllegalStateException(
                        "Webhook event not found"
                ));

        if ("PROCESSED".equalsIgnoreCase(
                event.getProcessingStatus())) {
            return;
        }

        if (!StringUtils.hasText(event.getRawPayload())) {
            throw new IllegalArgumentException(
                    "Webhook payload is empty"
            );
        }

        // Mark the event as currently processing.
        event.setProcessingStatus("PROCESSING");
        event.setProcessingStartedAt(
                LocalDateTime.now(APP_ZONE)
        );
        event.setNextAttemptAt(null);

        eventRepository.save(event);

        var webhook = parser.parse(event.getRawPayload());

        String subscriptionId = webhook.subscriptionId();

        if (!StringUtils.hasText(subscriptionId)) {
            throw new IllegalArgumentException(
                    "Cashfree subscription ID is missing"
            );
        }

        String eventType = normalize(webhook.eventType());

        BusinessSubscription existing = subscriptionRepository
                .findByMerchantSubscriptionId(subscriptionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "SmartBill subscription not found"
                ));

        switch (eventType) {

            case "SUBSCRIPTION_STATUS_CHANGED":
            case "SUBSCRIPTION_AUTH_STATUS":
                processProviderStatus(existing, webhook);
                break;

            case "SUBSCRIPTION_PAYMENT_SUCCESS":
                processPaymentSuccess(existing, webhook);
                break;

            case "SUBSCRIPTION_PAYMENT_FAILED":
                processPaymentFailure(
                        existing,
                        webhook,
                        SubscriptionPaymentStatus.FAILED
                );
                break;

            case "SUBSCRIPTION_PAYMENT_CANCELLED":
                processPaymentFailure(
                        existing,
                        webhook,
                        SubscriptionPaymentStatus.CANCELLED
                );
                break;

            case "SUBSCRIPTION_PAYMENT_NOTIFICATION_INITIATED":
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported Cashfree event: " + eventType
                );
        }

        // Mark webhook event as successfully processed.
        event.setProcessingStatus("PROCESSED");
        event.setProcessedAt(LocalDateTime.now(APP_ZONE));
        event.setProcessingStartedAt(null);
        event.setErrorMessage(null);
        event.setNextAttemptAt(null);

        eventRepository.save(event);
    }

    private void processProviderStatus(
            BusinessSubscription existing,
            CashfreeSubscriptionWebhookParser.ParsedWebhook webhook) {

        var response = cashfreeService.fetchSubscription(
                webhook.subscriptionId()
        );

        if (response == null
                || !webhook.subscriptionId().equals(
                response.getSubscriptionId())) {

            throw new IllegalStateException(
                    "Cashfree subscription verification failed"
            );
        }

        BusinessSubscription subscription =
                lockSubscription(existing.getId());

        SubscriptionStatus previousStatus = subscription.getStatus();

        if (StringUtils.hasText(response.getCfSubscriptionId())) {
            subscription.setCashfreeSubscriptionId(
                    response.getCfSubscriptionId()
            );
        }

        String authorizationStatus = null;

        if (response.getAuthorizationDetails() != null) {
            authorizationStatus = response.getAuthorizationDetails()
                    .getAuthorizationStatus();
        }

        SubscriptionStatus newStatus = mapProviderStatus(
                response.getSubscriptionStatus(),
                authorizationStatus
        );

        if (newStatus != null && newStatus != previousStatus) {

            applySubscriptionStatus(subscription, newStatus);

            subscriptionRepository.save(subscription);

            notifyStatusTransition(
                    subscription,
                    previousStatus,
                    newStatus
            );

        } else {
            subscriptionRepository.save(subscription);
        }
    }

    private void processPaymentSuccess(
            BusinessSubscription existing,
            CashfreeSubscriptionWebhookParser.ParsedWebhook webhook) {

        requirePaymentStatus(webhook.paymentStatus(), "SUCCESS");

        BusinessSubscription subscription =
                lockSubscription(existing.getId());

        SubscriptionStatus previousStatus = subscription.getStatus();

        if (StringUtils.hasText(webhook.cfSubscriptionId())) {
            subscription.setCashfreeSubscriptionId(
                    webhook.cfSubscriptionId()
            );
        }

        String paymentType = normalize(webhook.paymentType());

        if ("AUTH".equals(paymentType)) {

            verifyAuthorization(subscription, webhook);

            subscriptionRepository.save(subscription);

            if (previousStatus != subscription.getStatus()) {
                notifyStatusTransition(
                        subscription,
                        previousStatus,
                        subscription.getStatus()
                );
            }

            return;

        } else if ("CHARGE".equals(paymentType)) {

            validateRecurringPayment(subscription, webhook);

            String paymentId = getProviderPaymentId(webhook);

            SubscriptionPayment payment = paymentRepository
                    .findByProviderPaymentIdForUpdate(paymentId)
                    .orElse(null);

            if (payment != null) {

                validatePaymentOwnership(payment, subscription);

                if (payment.getPaymentStatus()
                        == SubscriptionPaymentStatus.SUCCESS) {
                    return;
                }

            } else {

                payment = new SubscriptionPayment();
                payment.setProviderPaymentId(paymentId);
                payment.setSubscription(subscription);
            }

            LocalDateTime paymentDate = parsePaymentDate(
                    webhook.paymentInitiatedDate(),
                    webhook.eventTime()
            );

            payment.setAmount(webhook.paymentAmount());
            payment.setCurrency(
                    resolvePaymentCurrency(
                            subscription,
                            webhook.paymentCurrency()
                    )
            );
            payment.setPaymentType(paymentType);
            payment.setPaymentStatus(
                    SubscriptionPaymentStatus.SUCCESS
            );
            payment.setFailureReason(null);
            payment.setPaidAt(paymentDate);

            paymentRepository.save(payment);

            LocalDateTime periodBase =
                    subscription.getEndDate() != null
                            && subscription.getEndDate().isAfter(paymentDate)
                            ? subscription.getEndDate()
                            : paymentDate;

            LocalDateTime newPeriodEnd = addBillingCycle(
                    periodBase,
                    subscription.getPlan().getBillingCycle()
            );

            if (subscription.getStartDate() == null) {
                subscription.setStartDate(paymentDate);
            }

            subscription.setEndDate(newPeriodEnd);
            subscription.setNextBillingDate(newPeriodEnd);

            if (subscription.getStatus() != SubscriptionStatus.CANCELLED
                    && subscription.getStatus() != SubscriptionStatus.EXPIRED) {

                subscription.setStatus(SubscriptionStatus.ACTIVE);
                subscription.setAutoRenew(true);
            }

            subscriptionRepository.save(subscription);

            if (subscription.getStatus() != previousStatus) {

                notifyStatusTransition(
                        subscription,
                        previousStatus,
                        subscription.getStatus()
                );

            } else if (previousStatus == SubscriptionStatus.ACTIVE) {

                notifyMembers(
                        subscription,
                        "Subscription Renewed",
                        "Your SmartBill subscription has been renewed successfully. "
                                + "Next billing date: "
                                + subscription.getNextBillingDate()
                );
            }

        } else {

            throw new IllegalArgumentException(
                    "Unsupported Cashfree payment type: " + paymentType
            );
        }
    }

    private void verifyAuthorization(
            BusinessSubscription subscription,
            CashfreeSubscriptionWebhookParser.ParsedWebhook webhook) {

        var response = cashfreeService.fetchSubscription(
                webhook.subscriptionId()
        );

        if (response == null
                || !webhook.subscriptionId().equals(
                response.getSubscriptionId())) {

            throw new IllegalStateException(
                    "Unable to verify subscription authorization"
            );
        }

        String authorizationStatus = null;

        if (response.getAuthorizationDetails() != null) {
            authorizationStatus = response.getAuthorizationDetails()
                    .getAuthorizationStatus();
        }

        SubscriptionStatus status = mapProviderStatus(
                response.getSubscriptionStatus(),
                authorizationStatus
        );

        if (status != null) {
            applySubscriptionStatus(subscription, status);
        }
    }

    private void processPaymentFailure(
            BusinessSubscription existing,
            CashfreeSubscriptionWebhookParser.ParsedWebhook webhook,
            SubscriptionPaymentStatus paymentStatus) {

        String paymentId = getProviderPaymentId(webhook);

        if (webhook.paymentAmount() == null
                || webhook.paymentAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Payment amount is missing or invalid"
            );
        }

        BusinessSubscription subscription =
                lockSubscription(existing.getId());

        String currency = resolvePaymentCurrency(
                subscription,
                webhook.paymentCurrency()
        );

        SubscriptionPayment payment = paymentRepository
                .findByProviderPaymentIdForUpdate(paymentId)
                .orElse(null);

        if (payment != null) {

            validatePaymentOwnership(payment, subscription);

            if (payment.getPaymentStatus()
                    == SubscriptionPaymentStatus.SUCCESS) {
                return;
            }
        }

        boolean newFailure = payment == null
                || payment.getPaymentStatus() != paymentStatus;

        if (payment == null) {

            payment = new SubscriptionPayment();
            payment.setProviderPaymentId(paymentId);
            payment.setSubscription(subscription);
        }

        payment.setAmount(webhook.paymentAmount());
        payment.setCurrency(currency);
        payment.setPaymentType(normalize(webhook.paymentType()));
        payment.setPaymentStatus(paymentStatus);
        payment.setFailureReason(
                truncate(webhook.failureReason(), 500)
        );

        paymentRepository.save(payment);

        if (newFailure) {

            notifyMembers(
                    subscription,
                    "Subscription Payment Failed",
                    "Your subscription payment could not be completed. "
                            + "Reason: "
                            + (StringUtils.hasText(webhook.failureReason())
                            ? truncate(webhook.failureReason(), 300)
                            : "Payment was unsuccessful.")
            );
        }
    }

    private void validatePaymentOwnership(
            SubscriptionPayment payment,
            BusinessSubscription subscription) {

        if (payment.getSubscription() == null
                || payment.getSubscription().getId() == null
                || subscription.getId() == null
                || !payment.getSubscription().getId()
                .equals(subscription.getId())) {

            throw new IllegalStateException(
                    "Provider payment ID belongs to another subscription"
            );
        }
    }

    private String resolvePaymentCurrency(
            BusinessSubscription subscription,
            String webhookCurrency) {

        if (subscription.getBusiness() == null
                || !StringUtils.hasText(
                subscription.getBusiness().getCurrencyCode())) {

            throw new IllegalStateException(
                    "Business currency is not configured"
            );
        }

        String expectedCurrency = subscription.getBusiness()
                .getCurrencyCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!StringUtils.hasText(webhookCurrency)) {
            return expectedCurrency;
        }

        String actualCurrency = webhookCurrency
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!expectedCurrency.equals(actualCurrency)) {
            throw new IllegalArgumentException(
                    "Payment currency does not match business currency"
            );
        }

        return actualCurrency;
    }

    private void notifyStatusTransition(
            BusinessSubscription subscription,
            SubscriptionStatus previousStatus,
            SubscriptionStatus newStatus) {

        if (newStatus == null || newStatus == previousStatus) {
            return;
        }

        switch (newStatus) {

            case ACTIVE:
                notifyMembers(
                        subscription,
                        "Subscription Activated",
                        "Your SmartBill subscription is now active."
                );
                break;

            case CANCELLED:
                notifyMembers(
                        subscription,
                        "Subscription Cancelled",
                        "Your SmartBill subscription has been cancelled."
                );
                break;

            case PAST_DUE:
                notifyMembers(
                        subscription,
                        "Subscription Payment Due",
                        "Your SmartBill subscription requires payment attention."
                );
                break;

            case EXPIRED:
                notifyMembers(
                        subscription,
                        "Subscription Expired",
                        "Your SmartBill subscription has expired."
                );
                break;

            default:
                break;
        }
    }

    private void notifyMembers(
            BusinessSubscription subscription,
            String title,
            String message) {

        if (subscription.getBusiness() == null
                || subscription.getBusiness().getId() == null) {
            return;
        }

        Long businessId = subscription.getBusiness().getId();

        List<BusinessMembership> memberships =
                membershipRepository.findByBusiness_IdAndActiveTrue(
                        businessId
                );

        for (BusinessMembership membership : memberships) {

            if (membership.getUser() == null
                    || membership.getUser().getId() == null) {
                continue;
            }

            notificationService.createNotification(
                    businessId,
                    membership.getUser().getId(),
                    NotificationType.SUBSCRIPTION,
                    title,
                    message
            );
        }
    }

    private String getProviderPaymentId(
            CashfreeSubscriptionWebhookParser.ParsedWebhook webhook) {

        String paymentId =
                StringUtils.hasText(webhook.cfPaymentId())
                        ? webhook.cfPaymentId()
                        : webhook.paymentId();

        if (!StringUtils.hasText(paymentId)) {
            throw new IllegalArgumentException(
                    "Cashfree payment ID is missing"
            );
        }

        return paymentId.trim();
    }

    private void validateRecurringPayment(
            BusinessSubscription subscription,
            CashfreeSubscriptionWebhookParser.ParsedWebhook webhook) {

        if (subscription.getPlan() == null
                || subscription.getBusiness() == null
                || subscription.getPlan().getPrice() == null) {

            throw new IllegalStateException(
                    "Subscription plan or business details are missing"
            );
        }

        if (webhook.paymentAmount() == null
                || webhook.paymentAmount().compareTo(
                subscription.getPlan().getPrice()) != 0) {

            throw new IllegalArgumentException(
                    "Recurring payment amount does not match the plan price"
            );
        }

        resolvePaymentCurrency(
                subscription,
                webhook.paymentCurrency()
        );
    }

    private BusinessSubscription lockSubscription(Long id) {

        return subscriptionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Subscription record not found"
                ));
    }

    private void applySubscriptionStatus(
            BusinessSubscription subscription,
            SubscriptionStatus status) {

        subscription.setStatus(status);

        if (status == SubscriptionStatus.ACTIVE) {

            if (subscription.getStartDate() == null) {
                subscription.setStartDate(LocalDateTime.now(APP_ZONE));
            }

            subscription.setAutoRenew(true);
        }

        if (status == SubscriptionStatus.CANCELLED) {

            if (subscription.getCancelledAt() == null) {
                subscription.setCancelledAt(LocalDateTime.now(APP_ZONE));
            }

            subscription.setAutoRenew(false);
        }

        if (status == SubscriptionStatus.PAST_DUE
                || status == SubscriptionStatus.EXPIRED) {

            subscription.setAutoRenew(false);
        }
    }

    private SubscriptionStatus mapProviderStatus(
            String providerStatus,
            String authorizationStatus) {

        String status = normalize(providerStatus);
        String authorization = normalize(authorizationStatus);

        if ("CANCELLED".equals(status)
                || "CUSTOMER_CANCELLED".equals(status)) {
            return SubscriptionStatus.CANCELLED;
        }

        if ("COMPLETED".equals(status)
                || "EXPIRED".equals(status)
                || "LINK_EXPIRED".equals(status)) {
            return SubscriptionStatus.EXPIRED;
        }

        if ("ON_HOLD".equals(status)
                || "CARD_EXPIRED".equals(status)) {
            return SubscriptionStatus.PAST_DUE;
        }

        if ("ACTIVE".equals(status)
                && "ACTIVE".equals(authorization)) {
            return SubscriptionStatus.ACTIVE;
        }

        return null;
    }

    private LocalDateTime addBillingCycle(
            LocalDateTime date,
            BillingCycle cycle) {

        if (cycle == BillingCycle.MONTHLY) {
            return date.plusMonths(1);
        }

        if (cycle == BillingCycle.YEARLY) {
            return date.plusYears(1);
        }

        throw new IllegalArgumentException(
                "Unsupported subscription billing cycle"
        );
    }

    private LocalDateTime parsePaymentDate(
            String paymentDate,
            String eventTime) {

        String value = StringUtils.hasText(paymentDate)
                ? paymentDate
                : eventTime;

        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(
                    "Cashfree payment date is missing"
            );
        }

        try {
            return OffsetDateTime.parse(value).toLocalDateTime();

        } catch (Exception ignored) {

            try {
                return LocalDateTime.parse(value);

            } catch (Exception ignoredAgain) {

                try {
                    return LocalDate.parse(value).atStartOfDay();

                } catch (Exception ignoredFinal) {

                    throw new IllegalArgumentException(
                            "Invalid Cashfree payment date"
                    );
                }
            }
        }
    }

    private void requirePaymentStatus(
            String actual,
            String expected) {

        if (!expected.equalsIgnoreCase(
                actual == null ? "" : actual.trim())) {

            throw new IllegalArgumentException(
                    "Unexpected payment status. Expected " + expected
            );
        }
    }

    private String truncate(String value, int maxLength) {

        if (value == null || value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength);
    }

    private String normalize(String value) {

        return value == null
                ? ""
                : value.trim().toUpperCase(Locale.ROOT);
    }
}
