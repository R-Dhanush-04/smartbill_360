
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.SubscriptionPayment;
import com.smartbill_backend.entity.SubscriptionPaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SuperAdminPaymentResponse(
        Long id,
        String providerPaymentId,
        Long subscriptionId,
        Long businessId,
        String businessName,
        String planName,
        BigDecimal amount,
        String currency,
        SubscriptionPaymentStatus paymentStatus,
        String paymentType,
        String failureReason,
        LocalDateTime createdAt,
        LocalDateTime paidAt
) {
    public static SuperAdminPaymentResponse from(SubscriptionPayment payment) {

        var subscription = payment.getSubscription();
        var business = subscription.getBusiness();
        var plan = subscription.getPlan();

        return new SuperAdminPaymentResponse(
                payment.getId(),
                payment.getProviderPaymentId(),
                subscription.getId(),
                business.getId(),
                business.getName(),
                plan.getName(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentStatus(),
                payment.getPaymentType(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getPaidAt()
        );
    }
}
