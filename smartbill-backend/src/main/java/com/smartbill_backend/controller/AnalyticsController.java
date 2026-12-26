package com.smartbill_backend.controller;

import com.smartbill_backend.dto.SalesAnalyticsResponse;
import com.smartbill_backend.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/sales")
    public SalesAnalyticsResponse getSalesAnalytics(@RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        return analyticsService.getSalesAnalytics(from, to);
    }
}