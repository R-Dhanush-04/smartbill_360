
package com.smartbill_backend.service;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

@Component
public class CashfreeSubscriptionWebhookParser {

    private final JsonMapper jsonMapper;

    public CashfreeSubscriptionWebhookParser(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public ParsedWebhook parse(String rawPayload) {

        if (!StringUtils.hasText(rawPayload)) {
            throw new IllegalArgumentException(
                    "Webhook payload cannot be empty"
            );
        }

        try {
            JsonNode root = jsonMapper.readTree(rawPayload);

            if (root == null || !root.isObject()) {
                throw new IllegalArgumentException(
                        "Invalid Cashfree webhook JSON"
                );
            }

            JsonNode data = root.path("data");

            String eventType = firstText(
                    root,
                    "type",
                    "event_type"
            );

            JsonNode subscriptionDetails =
                    data.path("subscription_details");

            String subscriptionId = firstText(
                    data,
                    "subscription_id"
            );

            if (subscriptionId == null) {
                subscriptionId = firstText(
                        subscriptionDetails,
                        "subscription_id"
                );
            }

            if (!StringUtils.hasText(eventType)
                    || !StringUtils.hasText(subscriptionId)) {

                throw new IllegalArgumentException(
                        "Missing webhook event type or subscription ID"
                );
            }

            String cfSubscriptionId = firstText(
                    data,
                    "cf_subscription_id"
            );

            if (cfSubscriptionId == null) {
                cfSubscriptionId = firstText(
                        subscriptionDetails,
                        "cf_subscription_id"
                );
            }

            JsonNode failureDetails =
                    data.path("failure_details");

            String failureReason = firstText(
                    failureDetails,
                    "failure_reason"
            );

            if (failureReason == null) {
                failureReason = firstText(
                        data.path("failureDetails"),
                        "failureReason"
                );
            }

            return new ParsedWebhook(
                    eventType,
                    subscriptionId,
                    cfSubscriptionId,
                    firstText(data, "payment_id"),
                    firstText(data, "cf_payment_id"),
                    firstText(data, "payment_type"),
                    firstText(data, "payment_status"),
                    firstDecimal(data, "payment_amount"),
                    firstText(data, "payment_currency"),
                    firstText(data, "payment_schedule_date"),
                    firstText(data, "payment_initiated_date"),
                    firstText(root, "event_time"),
                    failureReason
            );

        } catch (IllegalArgumentException exception) {
            throw exception;

        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Unable to parse Cashfree webhook",
                    exception
            );
        }
    }

    private String firstText(
            JsonNode node,
            String... fields
    ) {

        if (node == null || node.isMissingNode()
                || node.isNull()) {
            return null;
        }

        for (String field : fields) {

            JsonNode value = node.path(field);

            if (value.isMissingNode()
                    || value.isNull()
                    || !value.isValueNode()) {
                continue;
            }

            String result = value.asString();

            if (StringUtils.hasText(result)) {
                return result.trim();
            }
        }

        return null;
    }

    private BigDecimal firstDecimal(
            JsonNode node,
            String field
    ) {

        String value = firstText(node, field);

        if (value == null) {
            return null;
        }

        try {
            BigDecimal amount = new BigDecimal(value);

            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "Payment amount cannot be negative"
                );
            }

            return amount;

        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Invalid payment amount in webhook",
                    exception
            );
        }
    }

    public record ParsedWebhook(

            String eventType,

            String subscriptionId,

            String cfSubscriptionId,

            String paymentId,

            String cfPaymentId,

            String paymentType,

            String paymentStatus,

            BigDecimal paymentAmount,

            String paymentCurrency,

            String paymentScheduleDate,

            String paymentInitiatedDate,

            String eventTime,

            String failureReason

    ) {
    }
}
