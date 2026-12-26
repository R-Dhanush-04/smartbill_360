
package com.smartbill_backend.service;

import com.smartbill_backend.dto.PaymentRequest;
import com.smartbill_backend.dto.PaymentResponse;
import com.smartbill_backend.dto.PaymentSummaryResponse;

import com.smartbill_backend.entity.Invoice;
import com.smartbill_backend.entity.Payment;
import com.smartbill_backend.entity.PaymentMethod;
import com.smartbill_backend.entity.PaymentStatus;
import com.smartbill_backend.entity.NotificationType;

import com.smartbill_backend.repository.InvoiceRepository;
import com.smartbill_backend.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final CurrentUserService currentUserService;
    private final CustomerLedgerService customerLedgerService;
    private final InvoicePaymentService invoicePaymentService;
    private final NotificationService notificationService;

    public PaymentService(
            PaymentRepository paymentRepository,
            InvoiceRepository invoiceRepository,
            CurrentUserService currentUserService,
            CustomerLedgerService customerLedgerService,
            InvoicePaymentService invoicePaymentService,
            NotificationService notificationService) {

        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.currentUserService = currentUserService;
        this.customerLedgerService = customerLedgerService;
        this.invoicePaymentService = invoicePaymentService;
        this.notificationService = notificationService;
    }

    // CREATE CASH PAYMENT
    @Transactional
    public PaymentResponse createPayment(PaymentRequest request) {

        validatePaymentRequest(request);

        if (request.getPaymentMethod() != PaymentMethod.CASH) {
            throw new IllegalArgumentException(
                    "Use Cashfree checkout for online payments"
            );
        }

        Long currentUserId = currentUserService.getCurrentUserId();
        Long businessId = currentUserService.getCurrentBusinessId();

        if (currentUserId == null || businessId == null) {
            throw new AccessDeniedException(
                    "Valid business login is required"
            );
        }

        // Lock invoice to prevent concurrent payment updates
        Invoice invoice = invoiceRepository
                .findByIdAndBusinessIdForUpdate(
                        request.getInvoiceId(),
                        businessId
                )
                .orElseThrow(() ->
                        new IllegalArgumentException("Invoice not found")
                );

        validateCashierInvoiceOwnership(invoice, currentUserId);

        BigDecimal invoiceAmount = invoice.getTotalAmount();

        if (invoiceAmount == null
                || invoiceAmount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException("Invalid invoice amount");
        }

        BigDecimal paymentAmount = request.getAmount();

        if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be positive"
            );
        }

        if (paymentAmount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Payment amount cannot have more than 2 decimal places"
            );
        }

        BigDecimal totalPaid = getTotalPaid(
                invoice.getId(),
                businessId
        );

        BigDecimal balance = invoiceAmount.subtract(totalPaid);

        if (balance.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Invoice is already fully paid"
            );
        }

        if (paymentAmount.compareTo(balance) > 0) {
            throw new IllegalArgumentException(
                    "Payment amount exceeds invoice balance"
            );
        }

        String transactionReference =
                normalizeOptionalText(request.getTransactionReference());

        // Prevent duplicate transaction references when supplied
        if (transactionReference != null
                && paymentRepository
                .existsByBusiness_IdAndTransactionReference(
                        businessId,
                        transactionReference
                )) {

            throw new IllegalArgumentException(
                    "Transaction reference already exists"
            );
        }

        Payment payment = new Payment();

        payment.setInvoice(invoice);
        payment.setBusiness(invoice.getBusiness());
        payment.setAmount(paymentAmount);
        payment.setPaymentMethod(PaymentMethod.CASH);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setTransactionReference(transactionReference);
        payment.setNote(normalizeOptionalText(request.getNote()));

        Payment savedPayment = paymentRepository.save(payment);

        // Update invoice paid amount
        invoicePaymentService.applySuccessfulPayment(
                invoice,
                paymentAmount
        );

        invoiceRepository.save(invoice);

        // AUTOMATIC PAYMENT SUCCESS NOTIFICATION
        notificationService.createNotification(
                businessId,
                currentUserId,
                NotificationType.PAYMENT_SUCCESS,
                "Payment Successful",
                "Cash payment of "
                        + paymentAmount
                        + " received successfully for invoice "
                        + invoice.getInvoiceNumber()
                        + "."
        );

        return mapToResponse(savedPayment);
    }

    // VALIDATE PAYMENT REQUEST
    private void validatePaymentRequest(PaymentRequest request) {

        if (request == null
                || request.getInvoiceId() == null
                || request.getInvoiceId() <= 0
                || request.getAmount() == null
                || request.getPaymentMethod() == null) {

            throw new IllegalArgumentException(
                    "Invalid payment request"
            );
        }
    }

    // NORMALIZE OPTIONAL TEXT
    private String normalizeOptionalText(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    // GET TOTAL SUCCESSFUL PAYMENT
    @Transactional(readOnly = true)
    public BigDecimal getTotalPaid(
            Long invoiceId,
            Long businessId) {

        if (invoiceId == null || invoiceId <= 0
                || businessId == null || businessId <= 0) {

            throw new IllegalArgumentException(
                    "Invalid invoice or business ID"
            );
        }

        BigDecimal total = paymentRepository.getTotalPaidAmount(
                invoiceId,
                businessId,
                PaymentStatus.SUCCESS
        );

        return total == null ? BigDecimal.ZERO : total;
    }

    // GET PAYMENT HISTORY
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentHistory(Long invoiceId) {

        if (invoiceId == null || invoiceId <= 0) {
            throw new IllegalArgumentException("Invalid invoice ID");
        }

        Long currentUserId = currentUserService.getCurrentUserId();
        Long businessId = currentUserService.getCurrentBusinessId();

        Invoice invoice = invoiceRepository
                .findByIdAndBusinessId(invoiceId, businessId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invoice not found")
                );

        validateCashierInvoiceOwnership(invoice, currentUserId);

        return paymentRepository
                .findByInvoiceIdAndBusinessIdOrderByCreatedAtDesc(
                        invoiceId,
                        businessId
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET PAYMENT SUMMARY
    @Transactional(readOnly = true)
    public PaymentSummaryResponse getPaymentSummary(Long invoiceId) {

        if (invoiceId == null || invoiceId <= 0) {
            throw new IllegalArgumentException("Invalid invoice ID");
        }

        Long currentUserId = currentUserService.getCurrentUserId();
        Long businessId = currentUserService.getCurrentBusinessId();

        Invoice invoice = invoiceRepository
                .findByIdAndBusinessId(invoiceId, businessId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invoice not found")
                );

        validateCashierInvoiceOwnership(invoice, currentUserId);

        BigDecimal invoiceAmount = invoice.getTotalAmount();

        if (invoiceAmount == null
                || invoiceAmount.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalStateException("Invalid invoice amount");
        }

        BigDecimal totalPaid = getTotalPaid(invoiceId, businessId);

        BigDecimal balance = invoiceAmount.subtract(totalPaid);

        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "Paid amount exceeds invoice amount"
            );
        }

        String status;

        if (balance.compareTo(BigDecimal.ZERO) == 0) {
            status = "PAID";
        } else if (totalPaid.compareTo(BigDecimal.ZERO) > 0) {
            status = "PARTIALLY_PAID";
        } else {
            status = "UNPAID";
        }

        return new PaymentSummaryResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoiceAmount,
                totalPaid,
                balance,
                status
        );
    }

    // CASHIER CAN ACCESS ONLY THEIR OWN INVOICES
    private void validateCashierInvoiceOwnership(
            Invoice invoice,
            Long currentUserId) {

        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        boolean isCashier = authentication != null
                && authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_CASHIER".equals(authority.getAuthority())
                );

        if (isCashier
                && (currentUserId == null
                || invoice.getCreatedBy() == null
                || !currentUserId.equals(
                invoice.getCreatedBy().getId()
        ))) {

            throw new AccessDeniedException(
                    "Cashier can access only their own invoices"
            );
        }
    }

    // MAP ENTITY TO RESPONSE DTO
    private PaymentResponse mapToResponse(Payment payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getInvoice().getId(),
                payment.getInvoice().getInvoiceNumber(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getPaymentStatus(),
                payment.getGatewayOrderId(),
                payment.getTransactionReference(),
                payment.getNote(),
                payment.getCreatedAt()
        );
    }
}
