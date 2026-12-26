
package com.smartbill_backend.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.smartbill_backend.entity.*;
import com.smartbill_backend.repository.BusinessMembershipRepository;
import com.smartbill_backend.repository.CashfreeWebhookEventRepository;
import com.smartbill_backend.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
public class CashfreeInvoicePaymentWebhookProcessor {

    private final JsonMapper objectMapper;
    private final PaymentRepository paymentRepository;
    private final InvoicePaymentService invoicePaymentService;
    private final NotificationService notificationService;
    private final BusinessMembershipRepository membershipRepository;
    private final CashfreeWebhookEventRepository eventRepository;

    public CashfreeInvoicePaymentWebhookProcessor(
            JsonMapper objectMapper, PaymentRepository paymentRepository,
            InvoicePaymentService invoicePaymentService,
            NotificationService notificationService,
            BusinessMembershipRepository membershipRepository,
            CashfreeWebhookEventRepository eventRepository) {
        this.objectMapper = objectMapper;
        this.paymentRepository = paymentRepository;
        this.invoicePaymentService = invoicePaymentService;
        this.notificationService = notificationService;
        this.membershipRepository = membershipRepository;
        this.eventRepository = eventRepository;
    }

    @Transactional
    public void process(CashfreeWebhookEvent event) {

        if (event == null || event.getId() == null) {
            throw new IllegalArgumentException(
                    "Webhook event is required"
            );
        }

        CashfreeWebhookEvent storedEvent = eventRepository
                .findByIdForUpdate(event.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Webhook event not found"
                        ));

        if ("PROCESSED".equalsIgnoreCase(
                storedEvent.getProcessingStatus())) {
            return;
        }

        String rawPayload = storedEvent.getRawPayload();

        if (rawPayload == null || rawPayload.isBlank()) {
            throw new IllegalArgumentException(
                    "Webhook payload is empty"
            );
        }

        try {

            JsonNode root = objectMapper.readTree(rawPayload);

            if (root == null || !root.isObject()) {
                throw new IllegalArgumentException(
                        "Invalid Cashfree webhook payload"
                );
            }

            JsonNode data = root.path("data");
            JsonNode order = data.path("order");
            JsonNode paymentData = data.path("payment");

            if (!data.isObject()
                    || !order.isObject()
                    || !paymentData.isObject()) {

                throw new IllegalArgumentException(
                        "Invalid Cashfree payment payload structure"
                );
            }

            String orderId = text(order, "order_id");
            String paymentStatus = text(paymentData, "payment_status");
            String paymentId = text(paymentData, "cf_payment_id");
            String currency = text(paymentData, "payment_currency");

            if (orderId == null || paymentStatus == null) {
                throw new IllegalArgumentException(
                        "Payment order ID or status is missing"
                );
            }

            String normalizedStatus =
                    paymentStatus.toUpperCase(Locale.ROOT);

            Payment payment = paymentRepository
                    .findByGatewayOrderIdForUpdate(orderId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Payment order not found"
                            ));

            if (payment.getPaymentStatus() == null) {
                throw new IllegalStateException(
                        "Payment status is missing"
                );
            }

            /*
             * SUCCESS processing
             */
            if ("SUCCESS".equals(normalizedStatus)) {

                processSuccessfulPayment(
                        payment,
                        paymentId,
                        currency,
                        paymentData
                );

            }

            /*
             * FAILED / USER_DROPPED processing
             */
            else if ("FAILED".equals(normalizedStatus)
                    || "USER_DROPPED".equals(normalizedStatus)) {

                processFailedPayment(payment);

            }

            /*
             * Unsupported status
             */
            else {
                throw new IllegalArgumentException(
                        "Unsupported Cashfree payment status: "
                                + normalizedStatus
                );
            }

            markProcessed(storedEvent);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Cashfree invoice payment processing failed",
                    exception
            );
        }
    }

    private void processSuccessfulPayment(
            Payment payment,
            String paymentId,
            String currency,
            JsonNode paymentData) {

        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Cashfree payment reference is missing"
            );
        }

        BigDecimal receivedAmount = decimal(
                paymentData,
                "payment_amount"
        );

        if (receivedAmount == null
                || payment.getAmount() == null
                || receivedAmount.compareTo(payment.getAmount()) != 0) {

            throw new IllegalArgumentException(
                    "Cashfree payment amount mismatch"
            );
        }

        String expectedCurrency =
                payment.getBusiness().getCurrencyCode();

        if (currency == null
                || expectedCurrency == null
                || !currency.equalsIgnoreCase(expectedCurrency)) {

            throw new IllegalArgumentException(
                    "Cashfree payment currency mismatch"
            );
        }

        /*
         * Prevent duplicate transaction references.
         */
        Optional<Payment> existingPayment =
                paymentRepository
                        .findByBusiness_IdAndTransactionReference(
                                payment.getBusiness().getId(),
                                paymentId
                        );

        if (existingPayment.isPresent()
                && !existingPayment.get().getId().equals(payment.getId())) {

            throw new IllegalStateException(
                    "Cashfree transaction reference already used"
            );
        }

        /*
         * Already successful payment:
         * Verify that the reference matches before ignoring duplicate.
         */
        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {

            if (!paymentId.equals(
                    payment.getTransactionReference())) {

                throw new IllegalStateException(
                        "Successful payment reference mismatch"
                );
            }

            return;
        }

        if (payment.getPaymentStatus() != PaymentStatus.PENDING
                && payment.getPaymentStatus() != PaymentStatus.FAILED) {

            throw new IllegalStateException(
                    "Payment cannot be moved to SUCCESS from current state"
            );
        }

        Invoice invoice = payment.getInvoice();

        if (invoice == null
                || invoice.getId() == null
                || invoice.getBusiness() == null
                || !invoice.getBusiness().getId().equals(
                payment.getBusiness().getId())) {

            throw new IllegalStateException(
                    "Payment invoice ownership mismatch"
            );
        }

        /*
         * Apply payment to invoice.
         */
        invoicePaymentService.applySuccessfulPayment(
                invoice,
                payment.getAmount()
        );

        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setTransactionReference(paymentId);
        payment.setNote("Cashfree payment successful");

        paymentRepository.save(payment);

        notifyInvoiceOwner(
                payment,
                NotificationType.PAYMENT_SUCCESS,
                "Payment Successful",
                "Cashfree payment received successfully for invoice "
                        + invoice.getInvoiceNumber() + "."
        );
    }

    private void processFailedPayment(Payment payment) {

        /*
         * Never downgrade a successful payment.
         */
        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
            return;
        }

        /*
         * Do not overwrite other terminal states.
         */
        if (payment.getPaymentStatus() != PaymentStatus.PENDING) {
            return;
        }

        payment.setPaymentStatus(PaymentStatus.FAILED);
        payment.setNote("Cashfree payment failed");

        paymentRepository.save(payment);

        Invoice invoice = payment.getInvoice();

        if (invoice != null) {

            notifyInvoiceOwner(
                    payment,
                    NotificationType.PAYMENT_FAILED,
                    "Payment Failed",
                    "Cashfree payment failed for invoice "
                            + invoice.getInvoiceNumber() + "."
            );
        }
    }

    private void notifyInvoiceOwner(
            Payment payment,
            NotificationType type,
            String title,
            String message) {

        Invoice invoice = payment.getInvoice();

        if (invoice == null || invoice.getCreatedBy() == null) {
            return;
        }

        User creator = invoice.getCreatedBy();

        if (creator.getId() == null
                || payment.getBusiness() == null
                || payment.getBusiness().getId() == null) {
            return;
        }

        Long businessId = payment.getBusiness().getId();
        Long userId = creator.getId();

        boolean activeMember =
                membershipRepository
                        .existsByUser_IdAndBusiness_IdAndActiveTrue(
                                userId,
                                businessId
                        );

        if (activeMember) {

            notificationService.createNotification(
                    businessId,
                    userId,
                    type,
                    title,
                    message
            );
        }
    }

    private void markProcessed(CashfreeWebhookEvent event) {

        event.setProcessingStatus("PROCESSED");
        event.setProcessedAt(LocalDateTime.now());
        event.setErrorMessage(null);
        event.setNextAttemptAt(null);

        eventRepository.save(event);
    }

    private String text(JsonNode node, String field) {

        JsonNode value = node.get(field);

        if (value == null || value.isNull()) {
            return null;
        }

        String result = value.asText();

        return result == null || result.isBlank()
                ? null
                : result.trim();
    }

    private BigDecimal decimal(JsonNode node, String field) {

        JsonNode value = node.get(field);

        if (value == null || value.isNull()) {
            return null;
        }

        try {
            return new BigDecimal(value.asText());

        } catch (NumberFormatException exception) {

            throw new IllegalArgumentException(
                    "Invalid payment amount",
                    exception
            );
        }
    }
}
