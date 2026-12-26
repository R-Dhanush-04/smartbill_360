
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.LowStockAlertResponse;
import com.smartbill_backend.service.LowStockAlertService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/low-stock-alerts")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class LowStockAlertController {

    private final LowStockAlertService lowStockAlertService;

    public LowStockAlertController(
            LowStockAlertService lowStockAlertService) {

        this.lowStockAlertService = lowStockAlertService;
    }

    @GetMapping
    public List<LowStockAlertResponse> getLowStockAlerts(
            @RequestParam(required = false) Long branchId,
            @RequestParam(defaultValue = "10") Integer minimumStock) {

        return lowStockAlertService.getLowStockAlerts(
                branchId,
                minimumStock
        );
    }
}
