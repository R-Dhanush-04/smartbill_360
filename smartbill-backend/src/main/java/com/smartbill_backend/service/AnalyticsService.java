package com.smartbill_backend.service;

import com.smartbill_backend.dto.DailySalesResponse;
import com.smartbill_backend.dto.SalesAnalyticsResponse;
import com.smartbill_backend.repository.DailySalesProjection;
import com.smartbill_backend.repository.InvoiceRepository;
import com.smartbill_backend.security.CurrentBusiness;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class AnalyticsService {

    private static final long MAX_RANGE_DAYS = 366;

    private final InvoiceRepository invoiceRepository;
    private final CurrentBusiness currentBusiness;

    public AnalyticsService(
            InvoiceRepository invoiceRepository,
            CurrentBusiness currentBusiness) {
        this.invoiceRepository = invoiceRepository;
        this.currentBusiness = currentBusiness;
    }

    @Transactional(readOnly = true)
    public SalesAnalyticsResponse getSalesAnalytics(LocalDate from, LocalDate to) {

        if (from == null || to == null || from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid date range"
            );
        }

        if (ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date range cannot exceed 366 days"
            );
        }

        Long businessId = currentBusiness.getBusinessId();

        List<DailySalesProjection> results =
                invoiceRepository.findDailySalesBetween(
                        from.atStartOfDay(),
                        to.plusDays(1).atStartOfDay(),
                        businessId
                );

        List<DailySalesResponse> dailySales = results.stream()
                .map(result -> new DailySalesResponse(
                        result.getSalesDate(),
                        result.getTotalSales(),
                        result.getInvoiceCount()
                ))
                .toList();

        BigDecimal totalSales = dailySales.stream()
                .map(DailySalesResponse::getTotalSales)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalInvoices = dailySales.stream()
                .mapToLong(DailySalesResponse::getInvoiceCount)
                .sum();

        BigDecimal averageInvoiceValue = totalInvoices == 0
                ? BigDecimal.ZERO
                : totalSales.divide(
                BigDecimal.valueOf(totalInvoices),
                2,
                RoundingMode.HALF_UP
        );

        return new SalesAnalyticsResponse(
                totalSales,
                totalInvoices,
                averageInvoiceValue,
                dailySales
        );
    }
}