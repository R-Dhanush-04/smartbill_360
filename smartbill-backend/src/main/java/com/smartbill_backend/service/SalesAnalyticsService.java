
package com.smartbill_backend.service;

import com.smartbill_backend.dto.SalesAnalyticsResponse;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.InvoiceRepository;
import com.smartbill_backend.repository.SalesPeriodProjection;
import com.smartbill_backend.security.CurrentBusiness;
import com.smartbill_backend.dto.BestSellingProductResponse;
import com.smartbill_backend.repository.InvoiceItemRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SalesAnalyticsService {

    private final InvoiceRepository invoiceRepository;
    private final BranchRepository branchRepository;
    private final CurrentBusiness currentBusiness;
    private final InvoiceItemRepository invoiceItemRepository;

    public SalesAnalyticsService(
            InvoiceRepository invoiceRepository,
            BranchRepository branchRepository,
            CurrentBusiness currentBusiness,
            InvoiceItemRepository invoiceItemRepository) {

        this.invoiceRepository = invoiceRepository;
        this.branchRepository = branchRepository;
        this.currentBusiness = currentBusiness;
        this.invoiceItemRepository = invoiceItemRepository;
    }

    // Daily sales report
    @Transactional(readOnly = true)
    public List<SalesAnalyticsResponse> getDailySales(
            LocalDate startDate,
            LocalDate endDate,
            Long branchId) {

        validateDateRange(startDate, endDate);

        Long businessId = currentBusiness.getBusinessId();

        validateBranch(branchId, businessId);

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.plusDays(1).atStartOfDay();

        List<SalesPeriodProjection> results =
                invoiceRepository.findDailySalesAnalytics(
                        businessId,
                        start,
                        end,
                        branchId
                );

        return mapResults(results);
    }

    // Monthly sales report
    @Transactional(readOnly = true)
    public List<SalesAnalyticsResponse> getMonthlySales(
            int year,
            Long branchId) {

        validateYear(year);

        Long businessId = currentBusiness.getBusinessId();

        validateBranch(branchId, businessId);

        List<SalesPeriodProjection> results =
                invoiceRepository.findMonthlySalesAnalytics(
                        businessId,
                        year,
                        branchId
                );

        return mapResults(results);
    }

    // Yearly sales report
    @Transactional(readOnly = true)
    public List<SalesAnalyticsResponse> getYearlySales(
            int startYear,
            int endYear,
            Long branchId) {

        validateYear(startYear);
        validateYear(endYear);

        if (startYear > endYear) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start year cannot be greater than end year"
            );
        }

        Long businessId = currentBusiness.getBusinessId();

        validateBranch(branchId, businessId);

        List<SalesPeriodProjection> results =
                invoiceRepository.findYearlySalesAnalytics(
                        businessId,
                        startYear,
                        endYear,
                        branchId
                );

        return mapResults(results);
    }

    // Map analytics results with average invoice value
    private List<SalesAnalyticsResponse> mapResults(
            List<SalesPeriodProjection> results) {

        return results.stream()
                .map(result -> {

                    BigDecimal totalSales = result.getTotalSales() != null
                            ? result.getTotalSales()
                            : BigDecimal.ZERO;

                    long invoiceCount = result.getInvoiceCount() != null
                            ? result.getInvoiceCount()
                            : 0L;

                    BigDecimal averageInvoiceValue = BigDecimal.ZERO;

                    if (invoiceCount > 0) {
                        averageInvoiceValue = totalSales.divide(
                                BigDecimal.valueOf(invoiceCount),
                                2,
                                RoundingMode.HALF_UP
                        );
                    }

                    return new SalesAnalyticsResponse(
                            result.getPeriod(),
                            totalSales,
                            invoiceCount,
                            averageInvoiceValue,
                            List.of()
                    );
                })
                .toList();
    }

    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date and end date are required"
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date cannot be after end date"
            );
        }

        if (endDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be in the future"
            );
        }

        if (startDate.isBefore(endDate.minusYears(5))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date range cannot exceed five years"
            );
        }
    }

    private void validateYear(int year) {

        int currentYear = LocalDate.now().getYear();

        if (year < 2000 || year > currentYear) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid report year"
            );
        }
    }

    private void validateBranch(
            Long branchId,
            Long businessId) {

        if (branchId == null) {
            return;
        }

        if (branchId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid branch ID"
            );
        }

        branchRepository.findByIdAndBusinessIdAndActiveTrue(
                branchId,
                businessId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Branch not found"
        ));
    }

    @Transactional(readOnly = true)
    public List<BestSellingProductResponse> getBestSellingProducts(
            LocalDate startDate,
            LocalDate endDate,
            Long branchId,
            int limit) {

        validateDateRange(startDate, endDate);

        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Limit must be between 1 and 100"
            );
        }

        Long businessId = currentBusiness.getBusinessId();

        validateBranch(branchId, businessId);

        return invoiceItemRepository.findBestSellingProducts(
                        businessId,
                        startDate.atStartOfDay(),
                        endDate.plusDays(1).atStartOfDay(),
                        branchId,
                        limit
                ).stream()
                .map(item -> new BestSellingProductResponse(
                        item.getProductId(),
                        item.getProductName(),
                        item.getProductSku(),
                        item.getTotalQuantitySold(),
                        item.getTotalSales()
                ))
                .toList();
    }
}
