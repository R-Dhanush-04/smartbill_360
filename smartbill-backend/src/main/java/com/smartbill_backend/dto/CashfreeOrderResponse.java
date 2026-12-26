
package com.smartbill_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CashfreeOrderResponse(

        @JsonProperty("order_id")
        String orderId,

        @JsonProperty("payment_session_id")
        String paymentSessionId,

        @JsonProperty("order_status")
        String orderStatus

) {}
