
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.SalesAnalyticsResponse;
import com.smartbill_backend.service.SalesAnalyticsService;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.smartbill_backend.dto.BestSellingProductResponse;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/analytics/sales")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class SalesAnalyticsController {

    private final SalesAnalyticsService salesAnalyticsService;

    public SalesAnalyticsController(
            SalesAnalyticsService salesAnalyticsService) {

        this.salesAnalyticsService = salesAnalyticsService;
    }

    // Daily sales
    @GetMapping("/daily")
    public List<SalesAnalyticsResponse> getDailySales(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId) {

        return salesAnalyticsService.getDailySales(
                startDate,
                endDate,
                branchId
        );
    }

    // Monthly sales
    @GetMapping("/monthly")
    public List<SalesAnalyticsResponse> getMonthlySales(

            @RequestParam
            @Min(2000)
            @Max(9999)
            int year,

            @RequestParam(required = false)
            Long branchId) {

        return salesAnalyticsService.getMonthlySales(
                year,
                branchId
        );
    }

    // Yearly sales
    @GetMapping("/yearly")
    public List<SalesAnalyticsResponse> getYearlySales(

            @RequestParam
            @Min(2000)
            @Max(9999)
            int startYear,

            @RequestParam
            @Min(2000)
            @Max(9999)
            int endYear,

            @RequestParam(required = false)
            Long branchId) {

        return salesAnalyticsService.getYearlySales(
                startYear,
                endYear,
                branchId
        );
    }

    @GetMapping("/best-selling-products")
    public List<BestSellingProductResponse> getBestSellingProducts(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId,

            @RequestParam(defaultValue = "10")
            @Min(1)
            @Max(100)
            int limit) {

        return salesAnalyticsService.getBestSellingProducts(
                startDate,
                endDate,
                branchId,
                limit
        );
    }

}
