
package com.smartbill_backend.dto;

import java.math.BigDecimal;

public record PaymentSummaryResponse(

        Long invoiceId,

        String invoiceNumber,

        BigDecimal invoiceAmount,

        BigDecimal totalPaid,

        BigDecimal balanceAmount,

        String paymentStatus

) {}
