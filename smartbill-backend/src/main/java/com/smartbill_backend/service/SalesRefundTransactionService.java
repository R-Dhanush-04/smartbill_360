
package com.smartbill_backend.service;

import com.smartbill_backend.dto.CashfreeRefundResponse;
import com.smartbill_backend.entity.*;
import com.smartbill_backend.repository.PaymentRepository;
import com.smartbill_backend.repository.SalesReturnRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SalesRefundTransactionService {

    private final SalesReturnRepository salesReturnRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerLedgerService customerLedgerService;

    public SalesRefundTransactionService(
            SalesReturnRepository salesReturnRepository,
            PaymentRepository paymentRepository,
            CustomerLedgerService customerLedgerService) {

        this.salesReturnRepository = salesReturnRepository;
        this.paymentRepository = paymentRepository;
        this.customerLedgerService = customerLedgerService;
    }

    // Transaction 1: Reserve refund and commit before calling Cashfree.
    @Transactional
    public RefundCommand reserveRefund(Long returnId, Long businessId) {

        SalesReturn salesReturn = salesReturnRepository
                .findByIdAndBusinessIdForUpdate(returnId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sales return not found"));

        if (salesReturn.getStatus() != SalesReturnStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only completed sales returns can be refunded");
        }

        if (salesReturn.getRefundStatus() == SalesRefundStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Refund already completed");
        }

        if (salesReturn.getRefundStatus() == SalesRefundStatus.FAILED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Failed refund requires manual review");
        }

        BigDecimal refundAmount = salesReturn.getRefundAmount();

        if (refundAmount == null || refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid refund amount");
        }

        List<Payment> payments = paymentRepository
                .findByInvoiceIdAndBusinessIdAndPaymentStatus(
                        salesReturn.getInvoice().getId(),
                        businessId,
                        PaymentStatus.SUCCESS
                );

        if (payments.size() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Refund requires exactly one successful payment");
        }

        Payment payment = payments.get(0);

        if (payment.getPaymentMethod() != PaymentMethod.ONLINE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Online payment is required for Cashfree refund");
        }

        if (payment.getGatewayOrderId() == null
                || payment.getGatewayOrderId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment gateway order ID is missing");
        }

        if (payment.getAmount() == null
                || refundAmount.compareTo(payment.getAmount()) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Refund amount exceeds payment amount");
        }

        // Reuse the same refund ID and idempotency key during retries.
        if (salesReturn.getGatewayRefundId() != null) {

            if (salesReturn.getGatewayIdempotencyKey() == null
                    || salesReturn.getGatewayIdempotencyKey().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Refund idempotency key is missing. Manual review required");
            }

            return createCommand(salesReturn, payment);
        }

        String refundId = "RET-" + returnId + "-" +
                UUID.randomUUID().toString().replace("-", "");

        String idempotencyKey = UUID.randomUUID().toString();

        salesReturn.setGatewayRefundId(refundId);
        salesReturn.setGatewayIdempotencyKey(idempotencyKey);
        salesReturn.setRefundStatus(SalesRefundStatus.PROCESSING);

        salesReturnRepository.saveAndFlush(salesReturn);

        return createCommand(salesReturn, payment);
    }

    // Transaction 2: Save Cashfree response and update ledger.
    @Transactional
    public void completeRefund(
            RefundCommand command,
            CashfreeRefundResponse response) {

        SalesReturn salesReturn = salesReturnRepository
                .findByIdAndBusinessIdForUpdate(
                        command.returnId(),
                        command.businessId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sales return not found"));

        if (!command.refundId().equals(salesReturn.getGatewayRefundId())
                || !command.idempotencyKey().equals(
                salesReturn.getGatewayIdempotencyKey())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Refund request mismatch");
        }

        if (!command.refundId().equals(response.refundId())
                || !command.orderId().equals(response.orderId())
                || response.refundAmount() == null
                || command.amount().compareTo(response.refundAmount()) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Cashfree refund response validation failed");
        }

        if (response.cfRefundId() != null) {
            salesReturn.setGatewayRefundReference(response.cfRefundId());
        }

        SalesRefundStatus previousStatus = salesReturn.getRefundStatus();

        SalesRefundStatus newStatus =
                mapRefundStatus(response.refundStatus());

        salesReturn.setRefundStatus(newStatus);

        if (newStatus == SalesRefundStatus.COMPLETED
                && previousStatus != SalesRefundStatus.COMPLETED) {

            salesReturn.setRefundCompletedAt(LocalDateTime.now());

            salesReturnRepository.saveAndFlush(salesReturn);

            // Ledger entry is created only once on completion.
            customerLedgerService.recordRefund(salesReturn);

        } else {
            salesReturnRepository.save(salesReturn);
        }
    }

    // Used by refund verification before calling Cashfree.
    @Transactional(readOnly = true)
    public RefundCommand getRefundCommand(
            Long returnId,
            Long businessId) {

        SalesReturn salesReturn = salesReturnRepository
                .findByIdAndBusiness_Id(returnId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sales return not found"));

        if (salesReturn.getGatewayRefundId() == null
                || salesReturn.getGatewayIdempotencyKey() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Refund has not been initiated");
        }

        List<Payment> payments = paymentRepository
                .findByInvoiceIdAndBusinessIdAndPaymentStatus(
                        salesReturn.getInvoice().getId(),
                        businessId,
                        PaymentStatus.SUCCESS
                );

        if (payments.size() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to identify the original payment");
        }

        return createCommand(salesReturn, payments.get(0));
    }

    private RefundCommand createCommand(
            SalesReturn salesReturn,
            Payment payment) {

        return new RefundCommand(
                salesReturn.getId(),
                salesReturn.getBusiness().getId(),
                payment.getId(),
                payment.getGatewayOrderId(),
                salesReturn.getRefundAmount(),
                salesReturn.getGatewayRefundId(),
                salesReturn.getGatewayIdempotencyKey(),
                "Sales return refund " + salesReturn.getReturnNumber()
        );
    }

    private SalesRefundStatus mapRefundStatus(String status) {

        if (status == null) {
            return SalesRefundStatus.PROCESSING;
        }

        return switch (status.toUpperCase()) {
            case "SUCCESS", "COMPLETED" ->
                    SalesRefundStatus.COMPLETED;

            case "PENDING" ->
                    SalesRefundStatus.PENDING;

            case "ONHOLD", "PROCESSING" ->
                    SalesRefundStatus.PROCESSING;

            case "FAILED", "CANCELLED" ->
                    SalesRefundStatus.FAILED;

            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unknown Cashfree refund status");
        };
    }

    public record RefundCommand(
            Long returnId,
            Long businessId,
            Long paymentId,
            String orderId,
            BigDecimal amount,
            String refundId,
            String idempotencyKey,
            String note
    ) {
    }
}
