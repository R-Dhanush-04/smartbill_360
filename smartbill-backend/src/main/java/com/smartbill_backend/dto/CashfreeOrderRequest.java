
package com.smartbill_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record CashfreeOrderRequest(

        @JsonProperty("order_id")
        String orderId,

        @JsonProperty("order_amount")
        BigDecimal orderAmount,

        @JsonProperty("order_currency")
        String orderCurrency,

        @JsonProperty("customer_details")
        CustomerDetails customerDetails,

        @JsonProperty("order_meta")
        OrderMeta orderMeta

) {

    public record CustomerDetails(

            @JsonProperty("customer_id")
            String customerId,

            @JsonProperty("customer_phone")
            String customerPhone,

            @JsonProperty("customer_email")
            String customerEmail

    ) {}

    public record OrderMeta(

            @JsonProperty("return_url")
            String returnUrl

    ) {}
}
