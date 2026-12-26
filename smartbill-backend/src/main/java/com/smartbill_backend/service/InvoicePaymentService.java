
package com.smartbill_backend.service;

import com.smartbill_backend.entity.Invoice;
import com.smartbill_backend.entity.InvoicePaymentStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class InvoicePaymentService {

    @Transactional
    public void applySuccessfulPayment(Invoice invoice, BigDecimal amount) {

        if (invoice == null) {
            throw new IllegalArgumentException("Invoice cannot be null");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero");
        }

        BigDecimal totalAmount = invoice.getTotalAmount()
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal paidAmount = invoice.getPaidAmount() == null
                ? BigDecimal.ZERO
                : invoice.getPaidAmount().setScale(2, RoundingMode.HALF_UP);

        BigDecimal paymentAmount = amount.setScale(2, RoundingMode.HALF_UP);

        BigDecimal updatedPaidAmount = paidAmount.add(paymentAmount);

        if (updatedPaidAmount.compareTo(totalAmount) > 0) {
            throw new IllegalArgumentException(
                    "Payment exceeds invoice outstanding amount"
            );
        }

        invoice.setPaidAmount(updatedPaidAmount);

        if (updatedPaidAmount.compareTo(totalAmount) == 0) {
            invoice.setPaymentStatus(InvoicePaymentStatus.PAID);
        } else {
            invoice.setPaymentStatus(InvoicePaymentStatus.PARTIALLY_PAID);
        }
    }
}
