
package com.smartbill_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class CashfreeFetchSubscriptionResponse {

    @JsonProperty("subscription_id")
    private String subscriptionId;

    @JsonProperty("cf_subscription_id")
    private String cfSubscriptionId;

    @JsonProperty("subscription_status")
    private String subscriptionStatus;

    @JsonProperty("authorization_details")
    private AuthorizationDetails authorizationDetails;

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public String getCfSubscriptionId() {
        return cfSubscriptionId;
    }

    public String getSubscriptionStatus() {
        return subscriptionStatus;
    }

    public AuthorizationDetails getAuthorizationDetails() {
        return authorizationDetails;
    }

    public static class AuthorizationDetails {

        @JsonProperty("authorization_status")
        private String authorizationStatus;

        public String getAuthorizationStatus() {
            return authorizationStatus;
        }
    }
}
