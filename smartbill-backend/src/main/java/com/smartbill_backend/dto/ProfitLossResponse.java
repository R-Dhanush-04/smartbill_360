
package com.smartbill_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProfitLossResponse(

        LocalDate startDate,
        LocalDate endDate,
        Long branchId,

        BigDecimal totalSales,
        BigDecimal salesReturns,
        BigDecimal netSales,

        BigDecimal grossCogs,
        BigDecimal returnedCogs,
        BigDecimal netCogs,

        BigDecimal grossProfit,
        BigDecimal operatingExpenses,
        BigDecimal netProfit

) {
}
