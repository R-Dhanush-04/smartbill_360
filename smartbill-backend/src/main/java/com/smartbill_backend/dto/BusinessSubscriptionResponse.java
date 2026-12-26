
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.BusinessSubscription;
import com.smartbill_backend.entity.SubscriptionStatus;

import java.time.LocalDateTime;

public class BusinessSubscriptionResponse {

    private Long id;
    private Long businessId;
    private String businessName;
    private Long planId;
    private String planName;
    private SubscriptionStatus status;
    private String merchantSubscriptionId;
    private String cashfreeSubscriptionId;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private LocalDateTime nextBillingDate;
    private LocalDateTime cancelledAt;
    private Boolean autoRenew;
    private LocalDateTime createdAt;

    public BusinessSubscriptionResponse(BusinessSubscription subscription) {
        this.id = subscription.getId();

        this.businessId = subscription.getBusiness().getId();
        this.businessName = subscription.getBusiness().getName();

        this.planId = subscription.getPlan().getId();
        this.planName = subscription.getPlan().getName();

        this.status = subscription.getStatus();
        this.merchantSubscriptionId = subscription.getMerchantSubscriptionId();
        this.cashfreeSubscriptionId = subscription.getCashfreeSubscriptionId();

        this.startDate = subscription.getStartDate();
        this.endDate = subscription.getEndDate();
        this.nextBillingDate = subscription.getNextBillingDate();
        this.cancelledAt = subscription.getCancelledAt();

        this.autoRenew = subscription.getAutoRenew();
        this.createdAt = subscription.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getBusinessId() {
        return businessId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public Long getPlanId() {
        return planId;
    }

    public String getPlanName() {
        return planName;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public String getMerchantSubscriptionId() {
        return merchantSubscriptionId;
    }

    public String getCashfreeSubscriptionId() {
        return cashfreeSubscriptionId;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public LocalDateTime getNextBillingDate() {
        return nextBillingDate;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public Boolean getAutoRenew() {
        return autoRenew;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
