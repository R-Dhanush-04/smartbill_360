
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Payment;
import com.smartbill_backend.entity.PaymentMethod;
import com.smartbill_backend.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(

        Long id,

        Long invoiceId,

        String invoiceNumber,

        BigDecimal amount,

        PaymentMethod paymentMethod,

        PaymentStatus paymentStatus,

        String gatewayOrderId,

        String transactionReference,

        String note,

        LocalDateTime createdAt

) {

    public static PaymentResponse from(Payment payment) {

        if (payment == null) {
            throw new IllegalArgumentException("Payment cannot be null");
        }

        Long invoiceId = null;
        String invoiceNumber = null;

        if (payment.getInvoice() != null) {
            invoiceId = payment.getInvoice().getId();
            invoiceNumber = payment.getInvoice().getInvoiceNumber();
        }

        return new PaymentResponse(
                payment.getId(),
                invoiceId,
                invoiceNumber,
                payment.getAmount() != null ? payment.getAmount() : BigDecimal.ZERO,
                payment.getPaymentMethod(),
                payment.getPaymentStatus(),
                payment.getGatewayOrderId(),
                payment.getTransactionReference(),
                payment.getNote(),
                payment.getCreatedAt()
        );
    }
}
