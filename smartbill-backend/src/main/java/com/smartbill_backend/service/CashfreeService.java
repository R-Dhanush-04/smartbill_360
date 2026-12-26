
package com.smartbill_backend.service;

import com.smartbill_backend.dto.CashfreeOrderRequest;
import com.smartbill_backend.dto.CashfreeOrderResponse;
import com.smartbill_backend.dto.CashfreePaymentStatusResponse;
import com.smartbill_backend.dto.CashfreeRefundRequest;
import com.smartbill_backend.dto.CashfreeRefundResponse;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class CashfreeService {

    private final RestClient cashfreeRestClient;

    public CashfreeService(RestClient cashfreeRestClient) {
        this.cashfreeRestClient = cashfreeRestClient;
    }

    public CashfreeOrderResponse createOrder(
            CashfreeOrderRequest request,
            String idempotencyKey) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Cashfree order request is required");
        }

        validateIdempotencyKey(idempotencyKey);

        try {
            CashfreeOrderResponse response = cashfreeRestClient
                    .post()
                    .uri("/orders")
                    .header("x-idempotency-key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(CashfreeOrderResponse.class);

            if (response == null
                    || response.orderId() == null
                    || response.orderId().isBlank()
                    || response.paymentSessionId() == null
                    || response.paymentSessionId().isBlank()) {

                throw new IllegalStateException(
                        "Invalid response received from Cashfree");
            }

            return response;

        } catch (RestClientResponseException ex) {
            throw new IllegalStateException(
                    "Cashfree order creation failed. HTTP status: "
                            + ex.getStatusCode().value(), ex);

        } catch (ResourceAccessException ex) {
            throw new IllegalStateException(
                    "Unable to connect to Cashfree. Please try again.", ex);
        }
    }

    public List<CashfreePaymentStatusResponse> getPaymentsForOrder(
            String orderId) {

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "Cashfree order ID is required");
        }

        try {
            List<CashfreePaymentStatusResponse> response =
                    cashfreeRestClient
                            .get()
                            .uri("/orders/{orderId}/payments", orderId)
                            .accept(MediaType.APPLICATION_JSON)
                            .retrieve()
                            .body(new ParameterizedTypeReference<
                                    List<CashfreePaymentStatusResponse>>() {});

            if (response == null) {
                throw new IllegalStateException(
                        "No payment details received from Cashfree");
            }

            return response;

        } catch (RestClientResponseException ex) {
            throw new IllegalStateException(
                    "Cashfree payment verification failed. HTTP status: "
                            + ex.getStatusCode().value(), ex);

        } catch (ResourceAccessException ex) {
            throw new IllegalStateException(
                    "Unable to connect to Cashfree. Please try again.", ex);
        }
    }

    // Create refund.
    public CashfreeRefundResponse createRefund(
            String orderId,
            CashfreeRefundRequest request,
            String idempotencyKey) {

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "Cashfree order ID is required");
        }

        if (request == null
                || request.refundAmount() == null
                || request.refundAmount().compareTo(BigDecimal.ZERO) <= 0
                || request.refundId() == null
                || request.refundId().isBlank()) {

            throw new IllegalArgumentException(
                    "Valid refund details are required");
        }

        validateIdempotencyKey(idempotencyKey);

        try {
            CashfreeRefundResponse response = cashfreeRestClient
                    .post()
                    .uri("/orders/{orderId}/refunds", orderId)
                    .header("x-idempotency-key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(CashfreeRefundResponse.class);

            if (response == null
                    || response.refundId() == null
                    || response.refundId().isBlank()
                    || response.refundStatus() == null
                    || response.refundStatus().isBlank()) {

                throw new IllegalStateException(
                        "Invalid refund response received from Cashfree");
            }

            return response;

        } catch (RestClientResponseException ex) {
            throw new IllegalStateException(
                    "Cashfree refund creation failed. HTTP status: "
                            + ex.getStatusCode().value(), ex);

        } catch (ResourceAccessException ex) {
            throw new IllegalStateException(
                    "Unable to connect to Cashfree refund service.", ex);
        }
    }

    // Get refund status.
    public CashfreeRefundResponse getRefund(
            String orderId,
            String refundId) {

        if (orderId == null || orderId.isBlank()
                || refundId == null || refundId.isBlank()) {

            throw new IllegalArgumentException(
                    "Order ID and refund ID are required");
        }

        try {
            CashfreeRefundResponse response = cashfreeRestClient
                    .get()
                    .uri("/orders/{orderId}/refunds/{refundId}",
                            orderId, refundId)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(CashfreeRefundResponse.class);

            if (response == null) {
                throw new IllegalStateException(
                        "No refund details received from Cashfree");
            }

            return response;

        } catch (RestClientResponseException ex) {
            throw new IllegalStateException(
                    "Cashfree refund verification failed. HTTP status: "
                            + ex.getStatusCode().value(), ex);

        } catch (ResourceAccessException ex) {
            throw new IllegalStateException(
                    "Unable to connect to Cashfree refund service.", ex);
        }
    }

    private void validateIdempotencyKey(String idempotencyKey) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Idempotency key is required");
        }

        try {
            UUID parsed = UUID.fromString(idempotencyKey);

            if (!parsed.toString().equalsIgnoreCase(idempotencyKey)) {
                throw new IllegalArgumentException(
                        "Idempotency key must be a valid UUID");
            }

        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Idempotency key must be a valid UUID", ex);
        }
    }
}
