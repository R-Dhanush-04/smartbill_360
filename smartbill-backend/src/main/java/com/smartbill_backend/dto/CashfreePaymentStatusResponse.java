
package com.smartbill_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record CashfreePaymentStatusResponse(

        @JsonProperty("cf_payment_id")
        Long cfPaymentId,

        @JsonProperty("order_id")
        String orderId,

        @JsonProperty("payment_status")
        String paymentStatus,

        @JsonProperty("payment_amount")
        BigDecimal paymentAmount,

        @JsonProperty("payment_group")
        String paymentGroup,

        @JsonProperty("bank_reference")
        String bankReference

) {
}
