package com.smartbill_backend.dto;

import com.smartbill_backend.entity.SubscriptionPayment;
import com.smartbill_backend.entity.SubscriptionPaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SubscriptionPaymentResponse(
        Long id,
        String providerPaymentId,
        BigDecimal amount,
        String currency,
        SubscriptionPaymentStatus paymentStatus,
        String paymentType,
        String failureReason,
        LocalDateTime createdAt,
        LocalDateTime paidAt
) {
    public static SubscriptionPaymentResponse from(
            SubscriptionPayment payment
    ) {
        return new SubscriptionPaymentResponse(
                payment.getId(),
                payment.getProviderPaymentId(),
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