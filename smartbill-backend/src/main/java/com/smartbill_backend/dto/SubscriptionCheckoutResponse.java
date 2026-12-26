
package com.smartbill_backend.dto;

public class SubscriptionCheckoutResponse {

    private Long localSubscriptionId;
    private String cashfreeSubscriptionId;
    private String subscriptionSessionId;
    private String status;

    public SubscriptionCheckoutResponse(
            Long localSubscriptionId,
            String cashfreeSubscriptionId,
            String subscriptionSessionId,
            String status) {

        this.localSubscriptionId = localSubscriptionId;
        this.cashfreeSubscriptionId = cashfreeSubscriptionId;
        this.subscriptionSessionId = subscriptionSessionId;
        this.status = status;
    }

    public Long getLocalSubscriptionId() {
        return localSubscriptionId;
    }

    public String getCashfreeSubscriptionId() {
        return cashfreeSubscriptionId;
    }

    public String getSubscriptionSessionId() {
        return subscriptionSessionId;
    }

    public String getStatus() {
        return status;
    }
}
