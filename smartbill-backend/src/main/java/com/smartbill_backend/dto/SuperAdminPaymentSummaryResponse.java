
package com.smartbill_backend.dto;

import java.math.BigDecimal;

public record SuperAdminPaymentSummaryResponse(
        long totalPayments,
        long pendingPayments,
        long successfulPayments,
        long failedPayments,
        long cancelledPayments,
        BigDecimal successfulRevenue
) {
}
