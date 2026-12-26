
package com.smartbill_backend.dto;

import java.math.BigDecimal;

public record CashfreeCheckoutResponse(

        Long paymentId,

        Long invoiceId,

        String orderId,

        String paymentSessionId,

        BigDecimal amount,

        String orderStatus

) {}
