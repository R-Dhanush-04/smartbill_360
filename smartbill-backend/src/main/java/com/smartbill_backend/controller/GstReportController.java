
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.GstSummaryResponse;
import com.smartbill_backend.dto.Gstr1InvoiceResponse;
import com.smartbill_backend.service.GstReportService;

import jakarta.validation.constraints.NotNull;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports/gst")
@Validated
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class GstReportController {

    private final GstReportService gstReportService;

    public GstReportController(GstReportService gstReportService) {
        this.gstReportService = gstReportService;
    }

    // GST Summary Report
    @GetMapping("/summary")
    public GstSummaryResponse getGstSummary(
            @RequestParam
            @NotNull
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @NotNull
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId) {

        return gstReportService.getGstSummary(
                startDate, endDate, branchId
        );
    }

    // GSTR-1 Invoice-wise Report
    @GetMapping("/gstr1")
    public List<Gstr1InvoiceResponse> getGstr1Report(
            @RequestParam
            @NotNull
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @NotNull
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId) {

        return gstReportService.getGstr1Report(
                startDate, endDate, branchId
        );
    }
}
