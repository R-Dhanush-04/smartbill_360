package com.smartbill_backend.service;

import com.smartbill_backend.dto.CashfreeCheckoutRequest;
import com.smartbill_backend.dto.CashfreeCheckoutResponse;
import com.smartbill_backend.dto.CashfreeOrderRequest;
import com.smartbill_backend.dto.CashfreeOrderResponse;
import com.smartbill_backend.dto.CashfreePaymentStatusResponse;
import com.smartbill_backend.entity.Invoice;
import com.smartbill_backend.entity.InvoicePaymentStatus;
import com.smartbill_backend.entity.Payment;
import com.smartbill_backend.entity.PaymentMethod;
import com.smartbill_backend.entity.PaymentStatus;
import com.smartbill_backend.repository.InvoiceRepository;
import com.smartbill_backend.repository.PaymentRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.smartbill_backend.service.InvoicePaymentService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class CashfreePaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final CurrentUserService currentUserService;
    private final CashfreeService cashfreeService;
    private final InvoicePaymentService invoicePaymentService;
    @Value("${cashfree.return-url}")
    private String returnUrl;
    private final CustomerLedgerService customerLedgerService;
    public CashfreePaymentService(
            PaymentRepository paymentRepository,
            InvoiceRepository invoiceRepository,
            CurrentUserService currentUserService,
            CashfreeService cashfreeService,
            InvoicePaymentService invoicePaymentService, CustomerLedgerService customerLedgerService) {

        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.currentUserService = currentUserService;
        this.cashfreeService = cashfreeService;
        this.invoicePaymentService = invoicePaymentService;
        this.customerLedgerService = customerLedgerService;
    }

    // Create Cashfree checkout
    @Transactional
    public CashfreeCheckoutResponse createCheckout(
            CashfreeCheckoutRequest request) {

        validateCheckoutRequest(request);

        BigDecimal paymentAmount = normalizeAmount(request.amount());

        Long currentUserId = currentUserService.getCurrentUserId();
        Long businessId = currentUserService.getCurrentBusinessId();

        // Lock invoice to serialize checkout balance calculations.
        Invoice invoice = invoiceRepository
                .findByIdAndBusinessIdForUpdate(
                        request.invoiceId(),
                        businessId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invoice not found"));

        validateCashierOwnership(invoice, currentUserId);

        // Check idempotency.
        Payment existingPayment = paymentRepository
                .findByIdempotencyKeyAndBusinessId(
                        request.idempotencyKey(),
                        businessId)
                .orElse(null);

        if (existingPayment != null) {

            if (!existingPayment.getInvoice().getId().equals(invoice.getId())
                    || existingPayment.getAmount().compareTo(paymentAmount) != 0) {

                throw new IllegalArgumentException(
                        "Idempotency key already used for another payment");
            }

            if (existingPayment.getPaymentStatus() != PaymentStatus.PENDING) {
                throw new IllegalStateException(
                        "This payment request has already been processed");
            }

            if (existingPayment.getPaymentSessionId() != null) {
                return new CashfreeCheckoutResponse(
                        existingPayment.getId(),
                        invoice.getId(),
                        existingPayment.getGatewayOrderId(),
                        existingPayment.getPaymentSessionId(),
                        existingPayment.getAmount(),
                        "ACTIVE");
            }

            throw new IllegalStateException(
                    "Existing checkout is incomplete. Please contact support");
        }

        BigDecimal invoiceAmount = invoice.getTotalAmount();

        if (invoiceAmount == null
                || invoiceAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invalid invoice amount");
        }

        if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be positive");
        }

        // Successful payments already recorded for this invoice.
        BigDecimal totalPaid = paymentRepository.getTotalPaidAmount(
                invoice.getId(),
                businessId,
                PaymentStatus.SUCCESS);

        if (totalPaid == null) {
            totalPaid = BigDecimal.ZERO;
        }

        // Other pending online checkout attempts.
        BigDecimal totalPending = paymentRepository.getTotalPendingAmount(
                invoice.getId(),
                businessId,
                PaymentStatus.PENDING);

        if (totalPending == null) {
            totalPending = BigDecimal.ZERO;
        }

        BigDecimal availableBalance = invoiceAmount
                .subtract(totalPaid)
                .subtract(totalPending);

        if (availableBalance.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "No balance available for a new checkout");
        }

        if (paymentAmount.compareTo(availableBalance) > 0) {
            throw new IllegalArgumentException(
                    "Payment amount exceeds available invoice balance");
        }

        String orderId = "SB_" +
                UUID.randomUUID().toString().replace("-", "");

        // Save pending payment before contacting Cashfree.
        Payment payment = new Payment();

        payment.setInvoice(invoice);
        payment.setBusiness(invoice.getBusiness());
        payment.setAmount(paymentAmount);
        payment.setPaymentMethod(PaymentMethod.ONLINE);
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setGatewayOrderId(orderId);
        payment.setIdempotencyKey(request.idempotencyKey());
        payment.setNote("Cashfree online payment");

        Payment savedPayment = paymentRepository.save(payment);

        CashfreeOrderRequest.CustomerDetails customerDetails =
                new CashfreeOrderRequest.CustomerDetails(
                        "sb_b" + businessId + "_u" + currentUserId,
                        request.customerPhone(),
                        request.customerEmail());

        CashfreeOrderRequest.OrderMeta orderMeta =
                new CashfreeOrderRequest.OrderMeta(returnUrl);

        CashfreeOrderRequest orderRequest =
                new CashfreeOrderRequest(
                        orderId,
                        paymentAmount,
                        "INR",
                        customerDetails,
                        orderMeta);

        CashfreeOrderResponse cashfreeResponse =
                cashfreeService.createOrder(
                        orderRequest,
                        request.idempotencyKey());

        // Cashfree must return the same order ID sent by our backend.
        if (!orderId.equals(cashfreeResponse.orderId())) {
            throw new IllegalStateException(
                    "Cashfree returned an unexpected order ID");
        }

        savedPayment.setPaymentSessionId(
                cashfreeResponse.paymentSessionId());

        paymentRepository.save(savedPayment);

        return new CashfreeCheckoutResponse(
                savedPayment.getId(),
                invoice.getId(),
                orderId,
                cashfreeResponse.paymentSessionId(),
                paymentAmount,
                cashfreeResponse.orderStatus());
    }

    // Verify payment directly with Cashfree.
    @Transactional
    public CashfreePaymentStatusResponse verifyPayment(String orderId) {

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "Cashfree order ID is required");
        }

        Long currentUserId = currentUserService.getCurrentUserId();
        Long businessId = currentUserService.getCurrentBusinessId();

        Payment payment = paymentRepository
                .findByGatewayOrderIdForUpdate(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Payment not found"));

        if (!payment.getBusiness().getId().equals(businessId)) {
            throw new AccessDeniedException(
                    "Payment does not belong to your business");
        }

        validateCashierOwnership(payment.getInvoice(), currentUserId);

        if (payment.getPaymentMethod() != PaymentMethod.ONLINE) {
            throw new IllegalStateException(
                    "This is not a Cashfree online payment");
        }

        if (payment.getPaymentStatus() != PaymentStatus.PENDING
                && payment.getPaymentStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalStateException(
                    "Payment cannot be verified in its current status");
        }

        Invoice invoice = invoiceRepository
                .findByIdAndBusinessIdForUpdate(
                        payment.getInvoice().getId(),
                        businessId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invoice not found"));

        List<CashfreePaymentStatusResponse> attempts =
                cashfreeService.getPaymentsForOrder(orderId);

        if (attempts == null || attempts.isEmpty()) {
            throw new IllegalStateException(
                    "No payment attempts found for this order");
        }

        CashfreePaymentStatusResponse successfulAttempt = attempts.stream()
                .filter(attempt -> attempt != null)
                .filter(attempt -> orderId.equals(attempt.orderId()))
                .filter(attempt -> "SUCCESS".equalsIgnoreCase(
                        attempt.paymentStatus()))
                .filter(attempt -> attempt.paymentAmount() != null
                        && attempt.paymentAmount()
                        .compareTo(payment.getAmount()) == 0)
                .filter(attempt -> attempt.cfPaymentId() != null)
                .findFirst()
                .orElse(null);

        if (successfulAttempt == null) {
            throw new IllegalStateException(
                    "No matching successful Cashfree payment found");
        }

        String transactionReference =
                String.valueOf(successfulAttempt.cfPaymentId());

        // Idempotent verification: do not update invoice twice.
        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {

            if (!transactionReference.equals(
                    payment.getTransactionReference())) {
                throw new IllegalStateException(
                        "Payment already completed with another transaction");
            }

            return successfulAttempt;
        }

        BigDecimal totalPaid = paymentRepository.getTotalPaidAmount(
                invoice.getId(),
                businessId,
                PaymentStatus.SUCCESS);

        if (totalPaid == null) {
            totalPaid = BigDecimal.ZERO;
        }

        BigDecimal updatedPaidAmount =
                totalPaid.add(payment.getAmount());

        if (updatedPaidAmount.compareTo(invoice.getTotalAmount()) > 0) {
            throw new IllegalStateException(
                    "Payment exceeds invoice total amount");
        }

        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setTransactionReference(transactionReference);
        paymentRepository.save(payment);

        invoice.setPaidAmount(totalPaid);
        invoicePaymentService.applySuccessfulPayment(
                invoice,
                payment.getAmount()
        );

        invoiceRepository.save(invoice);

        customerLedgerService.recordPayment(payment);

        return successfulAttempt;
    }

    private void validateCheckoutRequest(CashfreeCheckoutRequest request) {

        if (request == null
                || request.invoiceId() == null
                || request.amount() == null
                || request.customerPhone() == null
                || request.customerPhone().isBlank()
                || request.idempotencyKey() == null
                || request.idempotencyKey().isBlank()) {

            throw new IllegalArgumentException(
                    "Invalid checkout request");
        }

        if (request.idempotencyKey().length() > 100) {
            throw new IllegalArgumentException(
                    "Idempotency key is too long");
        }

        // Cashfree requires a UUID idempotency key.
        try {
            UUID parsed = UUID.fromString(request.idempotencyKey());

            if (!parsed.toString().equalsIgnoreCase(
                    request.idempotencyKey())) {
                throw new IllegalArgumentException(
                        "Idempotency key must be a valid UUID");
            }
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Idempotency key must be a valid UUID", ex);
        }
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Payment amount supports maximum two decimal places", ex);
        }
    }

    private void validateCashierOwnership(
            Invoice invoice,
            Long currentUserId) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        boolean isCashier = authentication != null
                && authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_CASHIER".equals(authority.getAuthority()));

        if (isCashier
                && (invoice.getCreatedBy() == null
                || !currentUserId.equals(
                invoice.getCreatedBy().getId()))) {

            throw new AccessDeniedException(
                    "Cashier can only access their own invoices");
        }
    }
}