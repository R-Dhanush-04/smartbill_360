
package com.smartbill_backend.controller;

import com.smartbill_backend.entity.CashfreeWebhookEvent;
import com.smartbill_backend.service.CashfreeWebhookDispatcher;
import com.smartbill_backend.service.CashfreeWebhookService;
import com.smartbill_backend.service.CashfreeWebhookService.WebhookResult;
import com.smartbill_backend.service.CashfreeWebhookService.ResultType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks")
public class CashfreeWebhookController {

    private static final Logger log =
            LoggerFactory.getLogger(CashfreeWebhookController.class);

    private final CashfreeWebhookService webhookService;
    private final CashfreeWebhookDispatcher webhookDispatcher;

    public CashfreeWebhookController(
            CashfreeWebhookService webhookService,
            CashfreeWebhookDispatcher webhookDispatcher) {

        this.webhookService = webhookService;
        this.webhookDispatcher = webhookDispatcher;
    }

    @PostMapping(
            value = "/cashfree",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> handleCashfreeWebhook(

            @RequestBody String rawBody,

            @RequestHeader(
                    value = "x-webhook-timestamp",
                    required = false
            ) String timestamp,

            @RequestHeader(
                    value = "x-webhook-signature",
                    required = false
            ) String signature) {

        try {

            WebhookResult result = webhookService.receiveWebhook(
                    rawBody,
                    timestamp,
                    signature
            );

            if (result == null || result.type() == null) {
                return ResponseEntity
                        .status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Unable to process webhook");
            }

            if (result.type() == ResultType.INVALID_SIGNATURE) {
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid webhook signature");
            }

            if (result.type() == ResultType.INVALID_PAYLOAD) {
                return ResponseEntity
                        .badRequest()
                        .body("Invalid webhook payload");
            }

            if (result.type() == ResultType.DUPLICATE) {

                log.info(
                        "Duplicate Cashfree webhook acknowledged. Event ID: {}",
                        result.eventId()
                );

                return ResponseEntity.ok(
                        "Webhook already received"
                );
            }

            if (result.type() == ResultType.RECEIVED) {

                if (result.eventId() == null) {
                    return ResponseEntity
                            .status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body("Webhook event ID missing");
                }

                CashfreeWebhookEvent event =
                        webhookService.findEventById(result.eventId());

                webhookDispatcher.process(event);

                return ResponseEntity.ok("Webhook accepted");
            }

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Unexpected webhook result");

        } catch (Exception exception) {

            log.error(
                    "Cashfree webhook processing failed. Error type: {}",
                    exception.getClass().getSimpleName()
            );

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Webhook processing failed");
        }
    }
}
