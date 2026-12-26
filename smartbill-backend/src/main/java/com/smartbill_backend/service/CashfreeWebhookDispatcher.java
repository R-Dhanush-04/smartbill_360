
package com.smartbill_backend.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.smartbill_backend.entity.CashfreeWebhookEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Locale;

@Service
public class CashfreeWebhookDispatcher {

    private static final Logger log =
            LoggerFactory.getLogger(CashfreeWebhookDispatcher.class);

    private final ObjectMapper objectMapper;
    private final CashfreeSubscriptionWebhookProcessor subscriptionProcessor;
    private final CashfreeInvoicePaymentWebhookProcessor invoicePaymentProcessor;

    public CashfreeWebhookDispatcher(
            ObjectMapper objectMapper,
            CashfreeSubscriptionWebhookProcessor subscriptionProcessor,
            CashfreeInvoicePaymentWebhookProcessor invoicePaymentProcessor) {

        this.objectMapper = objectMapper;
        this.subscriptionProcessor = subscriptionProcessor;
        this.invoicePaymentProcessor = invoicePaymentProcessor;
    }

    public void process(CashfreeWebhookEvent event) {

        if (event == null || event.getId() == null) {
            throw new IllegalArgumentException(
                    "Invalid webhook event"
            );
        }

        if (!StringUtils.hasText(event.getRawPayload())) {
            throw new IllegalArgumentException(
                    "Webhook payload cannot be empty"
            );
        }

        try {

            JsonNode root = objectMapper.readTree(
                    event.getRawPayload()
            );

            if (root == null || !root.isObject()) {
                throw new IllegalArgumentException(
                        "Invalid webhook JSON structure"
                );
            }

            String eventType = readText(
                    root,
                    "type",
                    "event_type"
            );

            if (!StringUtils.hasText(eventType)) {
                throw new IllegalArgumentException(
                        "Webhook event type is missing"
                );
            }

            String normalizedType = eventType
                    .trim()
                    .toUpperCase(Locale.ROOT);

            if (normalizedType.startsWith("SUBSCRIPTION_")) {

                subscriptionProcessor.process(event);

                log.info(
                        "Subscription webhook dispatched. Event ID: {}",
                        event.getId()
                );

            } else if (
                    normalizedType.startsWith("PAYMENT_")
                            || normalizedType.equals("ORDER_PAID")
            ) {

                invoicePaymentProcessor.process(event);

                log.info(
                        "Invoice payment webhook dispatched. Event ID: {}",
                        event.getId()
                );

            } else {

                throw new IllegalArgumentException(
                        "Unsupported Cashfree webhook event: "
                                + normalizedType
                );
            }

        } catch (IllegalArgumentException exception) {

            throw exception;

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to dispatch Cashfree webhook event",
                    exception
            );
        }
    }

    private String readText(
            JsonNode root,
            String primaryField,
            String fallbackField) {

        JsonNode value = root.get(primaryField);

        if (value != null
                && !value.isNull()
                && StringUtils.hasText(value.asText())) {

            return value.asText();
        }

        value = root.get(fallbackField);

        if (value == null || value.isNull()) {
            return null;
        }

        return value.asText();
    }
}
