
package com.smartbill_backend.service;

import com.smartbill_backend.dto.ProfitLossResponse;
import com.smartbill_backend.entity.Invoice;
import com.smartbill_backend.entity.InvoiceItem;
import com.smartbill_backend.entity.SalesReturn;
import com.smartbill_backend.entity.SalesReturnItem;
import com.smartbill_backend.entity.SalesReturnStatus;

import com.smartbill_backend.repository.InvoiceRepository;
import com.smartbill_backend.repository.SalesReturnRepository;
import com.smartbill_backend.repository.ExpenseRepository;
import com.smartbill_backend.repository.BranchRepository;

import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

@Service
public class ProfitLossService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final int MONEY_SCALE = 2;

    private final InvoiceRepository invoiceRepository;
    private final SalesReturnRepository salesReturnRepository;
    private final ExpenseRepository expenseRepository;
    private final BranchRepository branchRepository;
    private final CurrentBusiness currentBusiness;

    public ProfitLossService(
            InvoiceRepository invoiceRepository,
            SalesReturnRepository salesReturnRepository,
            ExpenseRepository expenseRepository,
            BranchRepository branchRepository,
            CurrentBusiness currentBusiness
    ) {
        this.invoiceRepository = invoiceRepository;
        this.salesReturnRepository = salesReturnRepository;
        this.expenseRepository = expenseRepository;
        this.branchRepository = branchRepository;
        this.currentBusiness = currentBusiness;
    }

    @Transactional(readOnly = true)
    public ProfitLossResponse generateReport(
            LocalDate startDate,
            LocalDate endDate,
            Long branchId
    ) {

        validateDates(startDate, endDate);

        Long businessId = currentBusiness.getBusinessId();

        validateBusinessId(businessId);

        // Validate branch belongs to authenticated business.
        if (branchId != null) {

            if (branchId <= 0) {
                throw badRequest("Invalid branch ID");
            }

            branchRepository
                    .findByIdAndBusinessIdAndActiveTrue(
                            branchId,
                            businessId
                    )
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Branch not found or inactive"
                    ));
        }

        LocalDateTime startDateTime =
                startDate.atStartOfDay();

        LocalDateTime endDateTime =
                endDate.atTime(LocalTime.MAX);

        BigDecimal totalSales = ZERO;
        BigDecimal grossCogs = ZERO;

        // 1. Calculate sales and original COGS.
        List<Invoice> invoices =
                invoiceRepository
                        .findByBusinessIdOrderByCreatedAtDesc(
                                businessId
                        );

        for (Invoice invoice : invoices) {

            if (!isWithinDateRange(
                    invoice.getCreatedAt(),
                    startDateTime,
                    endDateTime
            )) {
                continue;
            }

            if (!matchesBranch(invoice, branchId)) {
                continue;
            }

            totalSales = totalSales.add(
                    safe(invoice.getTaxableAmount())
            );

            for (InvoiceItem item : invoice.getItems()) {

                BigDecimal unitCost =
                        safe(item.getCostPriceAtSale());

                int quantity = item.getQuantity() == null
                        ? 0
                        : item.getQuantity();

                BigDecimal itemCogs = unitCost
                        .multiply(BigDecimal.valueOf(quantity));

                grossCogs = grossCogs.add(itemCogs);
            }
        }

        // 2. Calculate completed sales returns.
        BigDecimal salesReturns = ZERO;
        BigDecimal returnedCogs = ZERO;

        List<SalesReturn> returns =
                salesReturnRepository
                        .findByBusiness_IdOrderByCreatedAtDesc(
                                businessId
                        );

        for (SalesReturn salesReturn : returns) {

            if (salesReturn.getStatus()
                    != SalesReturnStatus.COMPLETED) {
                continue;
            }

            if (!isWithinDateRange(
                    salesReturn.getCreatedAt(),
                    startDateTime,
                    endDateTime
            )) {
                continue;
            }

            if (branchId != null
                    && !Objects.equals(
                    salesReturn.getBranch().getId(),
                    branchId
            )) {
                continue;
            }

            for (SalesReturnItem returnItem
                    : salesReturn.getItems()) {

                InvoiceItem originalItem =
                        returnItem.getInvoiceItem();

                int returnedQuantity =
                        returnItem.getQuantity() == null
                                ? 0
                                : returnItem.getQuantity();

                int originalQuantity =
                        originalItem.getQuantity() == null
                                ? 0
                                : originalItem.getQuantity();

                if (returnedQuantity <= 0
                        || originalQuantity <= 0) {
                    continue;
                }

                // Reduce taxable sales proportionally.
                BigDecimal originalTaxableAmount =
                        safe(originalItem.getTaxableAmount());

                BigDecimal returnedTaxableAmount =
                        originalTaxableAmount
                                .multiply(
                                        BigDecimal.valueOf(
                                                returnedQuantity
                                        )
                                )
                                .divide(
                                        BigDecimal.valueOf(
                                                originalQuantity
                                        ),
                                        MONEY_SCALE,
                                        RoundingMode.HALF_UP
                                );

                salesReturns = salesReturns.add(
                        returnedTaxableAmount
                );

                // Reduce COGS using original cost snapshot.
                BigDecimal originalUnitCost =
                        safe(originalItem.getCostPriceAtSale());

                BigDecimal returnedCost =
                        originalUnitCost.multiply(
                                BigDecimal.valueOf(
                                        returnedQuantity
                                )
                        );

                returnedCogs = returnedCogs.add(
                        returnedCost
                );
            }
        }

        // 3. Calculate net sales.
        totalSales = money(totalSales);
        salesReturns = money(salesReturns);

        BigDecimal netSales = money(
                totalSales.subtract(salesReturns)
        );

        // 4. Calculate net COGS.
        grossCogs = money(grossCogs);
        returnedCogs = money(returnedCogs);

        BigDecimal netCogs = money(
                grossCogs.subtract(returnedCogs)
        );

        // 5. Calculate gross profit.
        BigDecimal grossProfit = money(
                netSales.subtract(netCogs)
        );

        // 6. Calculate operating expenses.
        BigDecimal operatingExpenses =
                expenseRepository.getExpenseTotal(
                        businessId,
                        branchId,
                        null,
                        startDate,
                        endDate
                );

        operatingExpenses = money(
                safe(operatingExpenses)
        );

        // 7. Calculate net profit.
        BigDecimal netProfit = money(
                grossProfit.subtract(operatingExpenses)
        );

        return new ProfitLossResponse(
                startDate,
                endDate,
                branchId,

                totalSales,
                salesReturns,
                netSales,

                grossCogs,
                returnedCogs,
                netCogs,

                grossProfit,
                operatingExpenses,
                netProfit
        );
    }

    private boolean matchesBranch(
            Invoice invoice,
            Long branchId
    ) {

        if (branchId == null) {
            return true;
        }

        return invoice.getBranch() != null
                && Objects.equals(
                invoice.getBranch().getId(),
                branchId
        );
    }

    private boolean isWithinDateRange(
            LocalDateTime dateTime,
            LocalDateTime start,
            LocalDateTime end
    ) {

        return dateTime != null
                && !dateTime.isBefore(start)
                && !dateTime.isAfter(end);
    }

    private void validateDates(
            LocalDate startDate,
            LocalDate endDate
    ) {

        if (startDate == null || endDate == null) {
            throw badRequest(
                    "Start date and end date are required"
            );
        }

        if (startDate.isAfter(endDate)) {
            throw badRequest(
                    "Start date cannot be after end date"
            );
        }
    }

    private void validateBusinessId(Long businessId) {

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Valid business context is required"
            );
        }
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private BigDecimal money(BigDecimal value) {
        return safe(value).setScale(
                MONEY_SCALE,
                RoundingMode.HALF_UP
        );
    }

    private ResponseStatusException badRequest(
            String message
    ) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
