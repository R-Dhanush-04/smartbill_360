package com.smartbill_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record CashfreeRefundRequest(

        @JsonProperty("refund_amount")
        BigDecimal refundAmount,

        @JsonProperty("refund_id")
        String refundId,

        @JsonProperty("refund_note")
        String refundNote,

        @JsonProperty("refund_speed")
        String refundSpeed
) {
}