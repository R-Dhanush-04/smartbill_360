
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.GstSummaryResponse;
import com.smartbill_backend.dto.Gstr1InvoiceResponse;
import com.smartbill_backend.service.GstReportService;
import com.smartbill_backend.service.ReportExportService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports/export")
@Validated
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class ReportExportController {

    private final GstReportService gstReportService;
    private final ReportExportService reportExportService;

    public ReportExportController(
            GstReportService gstReportService,
            ReportExportService reportExportService) {

        this.gstReportService = gstReportService;
        this.reportExportService = reportExportService;
    }

    // GST Summary PDF
    @GetMapping("/gst-summary/pdf")
    public ResponseEntity<byte[]> exportGstSummaryPdf(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId) throws Exception {

        GstSummaryResponse report =
                gstReportService.getGstSummary(
                        startDate, endDate, branchId
                );

        byte[] file =
                reportExportService.exportGstSummaryPdf(report);

        return download(file, "gst-summary.pdf",
                MediaType.APPLICATION_PDF);
    }

    // GST Summary Excel
    @GetMapping("/gst-summary/excel")
    public ResponseEntity<byte[]> exportGstSummaryExcel(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId) throws Exception {

        GstSummaryResponse report =
                gstReportService.getGstSummary(
                        startDate, endDate, branchId
                );

        byte[] file =
                reportExportService.exportGstSummaryExcel(report);

        return download(file, "gst-summary.xlsx",
                MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ));
    }

    // GSTR-1 PDF
    @GetMapping("/gstr1/pdf")
    public ResponseEntity<byte[]> exportGstr1Pdf(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId) throws Exception {

        List<Gstr1InvoiceResponse> report =
                gstReportService.getGstr1Report(
                        startDate, endDate, branchId
                );

        byte[] file =
                reportExportService.exportGstr1Pdf(report);

        return download(file, "gstr1-report.pdf",
                MediaType.APPLICATION_PDF);
    }

    // GSTR-1 Excel
    @GetMapping("/gstr1/excel")
    public ResponseEntity<byte[]> exportGstr1Excel(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId) throws Exception {

        List<Gstr1InvoiceResponse> report =
                gstReportService.getGstr1Report(
                        startDate, endDate, branchId
                );

        byte[] file =
                reportExportService.exportGstr1Excel(report);

        return download(file, "gstr1-report.xlsx",
                MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ));
    }

    private ResponseEntity<byte[]> download(
            byte[] file,
            String filename,
            MediaType mediaType) {

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\""
                )
                .body(file);
    }
}
