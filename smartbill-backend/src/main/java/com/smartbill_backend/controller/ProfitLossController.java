
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.ProfitLossResponse;
import com.smartbill_backend.service.ProfitLossService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ProfitLossController {

    private final ProfitLossService profitLossService;

    public ProfitLossController(
            ProfitLossService profitLossService
    ) {
        this.profitLossService = profitLossService;
    }

    @GetMapping("/profit-loss")
    public ProfitLossResponse getProfitLossReport(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Long branchId

    ) {

        return profitLossService.generateReport(
                startDate,
                endDate,
                branchId
        );
    }
}
