
package com.smartbill_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(
        name = "business_subscriptions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_business_subscription_merchant_id",
                        columnNames = "merchant_subscription_id"
                ),
                @UniqueConstraint(
                        name = "uk_business_subscription_cashfree_id",
                        columnNames = "cashfree_subscription_id"
                )
        },
        indexes = {
                @Index(
                        name = "idx_business_subscription_business",
                        columnList = "business_id, created_at"
                ),
                @Index(
                        name = "idx_business_subscription_status",
                        columnList = "status"
                )
        }
)
public class BusinessSubscription {

    private static final ZoneId PROJECT_ZONE =
            ZoneId.of("Asia/Kolkata");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlan plan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubscriptionStatus status = SubscriptionStatus.PENDING;

    @Column(
            name = "merchant_subscription_id",
            nullable = false,
            unique = true,
            length = 100
    )
    private String merchantSubscriptionId;

    @Column(
            name = "cashfree_subscription_id",
            unique = true,
            length = 100
    )
    private String cashfreeSubscriptionId;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private LocalDateTime nextBillingDate;

    private LocalDateTime cancelledAt;

    @Column(nullable = false)
    private Boolean autoRenew = true;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now(PROJECT_ZONE);

        validateRequiredFields();

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;

        if (status == null) {
            status = SubscriptionStatus.PENDING;
        }

        if (autoRenew == null) {
            autoRenew = true;
        }
    }

    @PreUpdate
    protected void onUpdate() {

        validateRequiredFields();

        updatedAt = LocalDateTime.now(PROJECT_ZONE);
    }

    private void validateRequiredFields() {

        if (business == null) {
            throw new IllegalStateException(
                    "Business is required for a subscription"
            );
        }

        if (plan == null) {
            throw new IllegalStateException(
                    "Subscription plan is required"
            );
        }

        if (merchantSubscriptionId == null
                || merchantSubscriptionId.isBlank()) {
            throw new IllegalStateException(
                    "Merchant subscription ID is required"
            );
        }

        if (merchantSubscriptionId.length() > 100) {
            throw new IllegalStateException(
                    "Merchant subscription ID exceeds 100 characters"
            );
        }

        if (cashfreeSubscriptionId != null
                && cashfreeSubscriptionId.isBlank()) {
            throw new IllegalStateException(
                    "Cashfree subscription ID cannot be blank"
            );
        }

        if (cashfreeSubscriptionId != null
                && cashfreeSubscriptionId.length() > 100) {
            throw new IllegalStateException(
                    "Cashfree subscription ID exceeds 100 characters"
            );
        }

        if (startDate != null && endDate != null
                && !endDate.isAfter(startDate)) {
            throw new IllegalStateException(
                    "Subscription end date must be after start date"
            );
        }

        if (nextBillingDate != null && startDate != null
                && nextBillingDate.isBefore(startDate)) {
            throw new IllegalStateException(
                    "Next billing date cannot be before start date"
            );
        }
    }

    public Long getId() {
        return id;
    }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }

    public SubscriptionPlan getPlan() {
        return plan;
    }

    public void setPlan(SubscriptionPlan plan) {
        this.plan = plan;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public void setStatus(SubscriptionStatus status) {
        this.status = status;
    }

    public String getMerchantSubscriptionId() {
        return merchantSubscriptionId;
    }

    public void setMerchantSubscriptionId(String merchantSubscriptionId) {
        this.merchantSubscriptionId = merchantSubscriptionId;
    }

    public String getCashfreeSubscriptionId() {
        return cashfreeSubscriptionId;
    }

    public void setCashfreeSubscriptionId(String cashfreeSubscriptionId) {
        this.cashfreeSubscriptionId = cashfreeSubscriptionId;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public LocalDateTime getNextBillingDate() {
        return nextBillingDate;
    }

    public void setNextBillingDate(LocalDateTime nextBillingDate) {
        this.nextBillingDate = nextBillingDate;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public Boolean getAutoRenew() {
        return autoRenew;
    }

    public void setAutoRenew(Boolean autoRenew) {
        this.autoRenew = autoRenew;
    }

    public Long getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
