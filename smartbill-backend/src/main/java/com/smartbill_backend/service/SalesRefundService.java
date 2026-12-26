
package com.smartbill_backend.service;

import com.smartbill_backend.dto.CashfreeRefundRequest;
import com.smartbill_backend.dto.CashfreeRefundResponse;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SalesRefundService {

    private final CashfreeService cashfreeService;
    private final CurrentBusiness currentBusiness;
    private final SalesRefundTransactionService refundTransactionService;
    private final AuditLogService auditLogService;

    public SalesRefundService(
            CashfreeService cashfreeService,
            CurrentBusiness currentBusiness,
            SalesRefundTransactionService refundTransactionService,
            AuditLogService auditLogService) {

        this.cashfreeService = cashfreeService;
        this.currentBusiness = currentBusiness;
        this.refundTransactionService = refundTransactionService;
        this.auditLogService = auditLogService;
    }

    // Initiate Cashfree refund.
    public CashfreeRefundResponse initiateRefund(Long returnId) {

        Long businessId = currentBusiness.getBusinessId();

        // Transaction 1:
        // Reserve refund and commit before external API call.
        SalesRefundTransactionService.RefundCommand command =
                refundTransactionService.reserveRefund(
                        returnId,
                        businessId
                );

        CashfreeRefundRequest request =
                new CashfreeRefundRequest(
                        command.amount(),
                        command.refundId(),
                        command.note(),
                        "STANDARD"
                );

        CashfreeRefundResponse response;

        try {

            // External Cashfree API call.
            // Reuse the persisted idempotency key.
            response = cashfreeService.createRefund(
                    command.orderId(),
                    request,
                    command.idempotencyKey()
            );

            if (response == null) {
                throw new IllegalStateException(
                        "Cashfree returned an empty response"
                );
            }

        } catch (Exception exception) {

            // Do not reset refund status.
            // Keep PROCESSING for later verification.
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Refund result is uncertain. Verify refund status before retrying.",
                    exception
            );
        }

        // Transaction 2:
        // Validate response, update refund status and customer ledger.
        refundTransactionService.completeRefund(
                command,
                response
        );

        auditLogService.log(
                "CREATE",
                "SALES_REFUND",
                returnId,
                "Cashfree refund initiated. Refund ID: "
                        + command.refundId()
        );

        return response;
    }

    // Verify existing Cashfree refund.
    public CashfreeRefundResponse verifyRefund(Long returnId) {

        Long businessId = currentBusiness.getBusinessId();

        // Get previously reserved refund details.
        SalesRefundTransactionService.RefundCommand command =
                refundTransactionService.getRefundCommand(
                        returnId,
                        businessId
                );

        CashfreeRefundResponse response;

        try {

            // Check existing refund with Cashfree.
            response = cashfreeService.getRefund(
                    command.orderId(),
                    command.refundId()
            );

            if (response == null) {
                throw new IllegalStateException(
                        "Cashfree returned an empty verification response"
                );
            }

        } catch (Exception exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to verify Cashfree refund status",
                    exception
            );
        }

        // Reuse transaction service for validation,
        // status update and one-time ledger entry.
        refundTransactionService.completeRefund(
                command,
                response
        );

        auditLogService.log(
                "VERIFY",
                "SALES_REFUND",
                returnId,
                "Cashfree refund status verified: "
                        + response.refundStatus()
        );

        return response;
    }
}
