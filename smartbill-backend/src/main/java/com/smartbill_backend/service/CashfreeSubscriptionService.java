
package com.smartbill_backend.service;

import com.smartbill_backend.dto.CashfreeSubscriptionRequest;
import com.smartbill_backend.dto.CashfreeSubscriptionResponse;
import com.smartbill_backend.dto.CashfreeFetchSubscriptionResponse;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Service
public class CashfreeSubscriptionService {

    private final RestClient cashfreeRestClient;

    public CashfreeSubscriptionService(
            @Qualifier("cashfreeRestClient")
            RestClient cashfreeRestClient) {

        this.cashfreeRestClient = cashfreeRestClient;
    }

    // Create subscription in Cashfree.
    public CashfreeSubscriptionResponse createSubscription(
            CashfreeSubscriptionRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subscription request is required"
            );
        }

        try {

            CashfreeSubscriptionResponse response =
                    cashfreeRestClient.post()
                            .uri("/subscriptions")
                            .body(request)
                            .retrieve()
                            .body(CashfreeSubscriptionResponse.class);

            if (response == null
                    || response.getSubscriptionSessionId() == null
                    || response.getSubscriptionSessionId().isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid response received from Cashfree"
                );
            }

            return response;

        } catch (RestClientResponseException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Cashfree subscription creation failed",
                    exception
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to communicate with Cashfree",
                    exception
            );
        }
    }

    // Cancel an existing Cashfree subscription.
    public void cancelSubscription(String cashfreeSubscriptionId) {

        validateSubscriptionId(cashfreeSubscriptionId);

        try {

            cashfreeRestClient.post()
                    .uri(
                            "/subscriptions/{subscriptionId}/manage",
                            cashfreeSubscriptionId
                    )
                    .body(Map.of(
                            "subscription_id", cashfreeSubscriptionId,
                            "action", "CANCEL"
                    ))
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Cashfree subscription cancellation failed",
                    exception
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to communicate with Cashfree",
                    exception
            );
        }
    }

    // Fetch subscription details from Cashfree.
    public CashfreeFetchSubscriptionResponse fetchSubscription(
            String subscriptionId) {

        validateSubscriptionId(subscriptionId);

        try {

            CashfreeFetchSubscriptionResponse response =
                    cashfreeRestClient.get()
                            .uri(
                                    "/subscriptions/{subscriptionId}",
                                    subscriptionId
                            )
                            .retrieve()
                            .body(CashfreeFetchSubscriptionResponse.class);

            if (response == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid response received from Cashfree"
                );
            }

            return response;

        } catch (RestClientResponseException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Cashfree subscription fetch failed",
                    exception
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to communicate with Cashfree",
                    exception
            );
        }
    }

    // Common subscription ID validation.
    private void validateSubscriptionId(String subscriptionId) {

        if (subscriptionId == null
                || subscriptionId.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cashfree subscription ID is required"
            );
        }

        if (subscriptionId.length() > 250) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid Cashfree subscription ID"
            );
        }
    }
}
