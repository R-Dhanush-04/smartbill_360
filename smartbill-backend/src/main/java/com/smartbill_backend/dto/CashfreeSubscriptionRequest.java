
package com.smartbill_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

public class CashfreeSubscriptionRequest {

    @JsonProperty("subscription_id")
    private String subscriptionId;

    @JsonProperty("customer_details")
    private CustomerDetails customerDetails;

    @JsonProperty("plan_details")
    private PlanDetails planDetails;

    @JsonProperty("authorization_details")
    private AuthorizationDetails authorizationDetails;

    @JsonProperty("subscription_meta")
    private SubscriptionMeta subscriptionMeta;

    @JsonProperty("subscription_expiry_time")
    private String subscriptionExpiryTime;

    @JsonProperty("subscription_first_charge_time")
    private String subscriptionFirstChargeTime;

    public CashfreeSubscriptionRequest(
            String subscriptionId,
            CustomerDetails customerDetails,
            PlanDetails planDetails,
            AuthorizationDetails authorizationDetails,
            SubscriptionMeta subscriptionMeta,
            String subscriptionExpiryTime,
            String subscriptionFirstChargeTime) {

        this.subscriptionId = subscriptionId;
        this.customerDetails = customerDetails;
        this.planDetails = planDetails;
        this.authorizationDetails = authorizationDetails;
        this.subscriptionMeta = subscriptionMeta;
        this.subscriptionExpiryTime = subscriptionExpiryTime;
        this.subscriptionFirstChargeTime = subscriptionFirstChargeTime;
    }

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public CustomerDetails getCustomerDetails() {
        return customerDetails;
    }

    public PlanDetails getPlanDetails() {
        return planDetails;
    }

    public AuthorizationDetails getAuthorizationDetails() {
        return authorizationDetails;
    }

    public SubscriptionMeta getSubscriptionMeta() {
        return subscriptionMeta;
    }

    public String getSubscriptionExpiryTime() {
        return subscriptionExpiryTime;
    }

    public String getSubscriptionFirstChargeTime() {
        return subscriptionFirstChargeTime;
    }

    public static class CustomerDetails {

        @JsonProperty("customer_name")
        private String customerName;

        @JsonProperty("customer_email")
        private String customerEmail;

        @JsonProperty("customer_phone")
        private String customerPhone;

        public CustomerDetails(
                String customerName,
                String customerEmail,
                String customerPhone) {
            this.customerName = customerName;
            this.customerEmail = customerEmail;
            this.customerPhone = customerPhone;
        }

        public String getCustomerName() {
            return customerName;
        }

        public String getCustomerEmail() {
            return customerEmail;
        }

        public String getCustomerPhone() {
            return customerPhone;
        }
    }

    public static class PlanDetails {

        @JsonProperty("plan_name")
        private String planName;

        @JsonProperty("plan_type")
        private String planType = "PERIODIC";

        @JsonProperty("plan_currency")
        private String planCurrency = "INR";

        @JsonProperty("plan_amount")
        private BigDecimal planAmount;

        @JsonProperty("plan_max_amount")
        private BigDecimal planMaxAmount;

        @JsonProperty("plan_max_cycles")
        private Integer planMaxCycles;

        @JsonProperty("plan_intervals")
        private Integer planIntervals = 1;

        @JsonProperty("plan_interval_type")
        private String planIntervalType;

        @JsonProperty("plan_note")
        private String planNote;

        public PlanDetails(
                String planName,
                BigDecimal planAmount,
                BigDecimal planMaxAmount,
                Integer planMaxCycles,
                String planIntervalType,
                String planNote) {

            this.planName = planName;
            this.planAmount = planAmount;
            this.planMaxAmount = planMaxAmount;
            this.planMaxCycles = planMaxCycles;
            this.planIntervalType = planIntervalType;
            this.planNote = planNote;
        }

        public String getPlanName() {
            return planName;
        }

        public String getPlanType() {
            return planType;
        }

        public String getPlanCurrency() {
            return planCurrency;
        }

        public BigDecimal getPlanAmount() {
            return planAmount;
        }

        public BigDecimal getPlanMaxAmount() {
            return planMaxAmount;
        }

        public Integer getPlanMaxCycles() {
            return planMaxCycles;
        }

        public Integer getPlanIntervals() {
            return planIntervals;
        }

        public String getPlanIntervalType() {
            return planIntervalType;
        }

        public String getPlanNote() {
            return planNote;
        }
    }

    public static class AuthorizationDetails {

        @JsonProperty("authorization_amount")
        private BigDecimal authorizationAmount;

        @JsonProperty("authorization_amount_refund")
        private Boolean authorizationAmountRefund;

        @JsonProperty("payment_methods")
        private List<String> paymentMethods;

        public AuthorizationDetails(
                BigDecimal authorizationAmount,
                Boolean authorizationAmountRefund,
                List<String> paymentMethods) {

            this.authorizationAmount = authorizationAmount;
            this.authorizationAmountRefund = authorizationAmountRefund;
            this.paymentMethods = paymentMethods;
        }

        public BigDecimal getAuthorizationAmount() {
            return authorizationAmount;
        }

        public Boolean getAuthorizationAmountRefund() {
            return authorizationAmountRefund;
        }

        public List<String> getPaymentMethods() {
            return paymentMethods;
        }
    }

    public static class SubscriptionMeta {

        @JsonProperty("return_url")
        private String returnUrl;

        @JsonProperty("notification_channel")
        private List<String> notificationChannel;

        @JsonProperty("session_id_expiry")
        private String sessionIdExpiry;

        public SubscriptionMeta(
                String returnUrl,
                List<String> notificationChannel,
                String sessionIdExpiry) {

            this.returnUrl = returnUrl;
            this.notificationChannel = notificationChannel;
            this.sessionIdExpiry = sessionIdExpiry;
        }

        public String getReturnUrl() {
            return returnUrl;
        }

        public List<String> getNotificationChannel() {
            return notificationChannel;
        }

        public String getSessionIdExpiry() {
            return sessionIdExpiry;
        }
    }
}
