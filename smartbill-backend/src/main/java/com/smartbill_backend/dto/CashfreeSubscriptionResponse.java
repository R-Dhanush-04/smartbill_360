
package com.smartbill_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class CashfreeSubscriptionResponse {

    @JsonProperty("subscription_id")
    private String subscriptionId;

    @JsonProperty("cf_subscription_id")
    private String cfSubscriptionId;

    @JsonProperty("subscription_session_id")
    private String subscriptionSessionId;

    @JsonProperty("subscription_status")
    private String subscriptionStatus;

    @JsonProperty("subscription_expiry_time")
    private String subscriptionExpiryTime;

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public String getCfSubscriptionId() {
        return cfSubscriptionId;
    }

    public String getSubscriptionSessionId() {
        return subscriptionSessionId;
    }

    public String getSubscriptionStatus() {
        return subscriptionStatus;
    }

    public String getSubscriptionExpiryTime() {
        return subscriptionExpiryTime;
    }
}
