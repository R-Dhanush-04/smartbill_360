
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.BranchStockReportResponse;
import com.smartbill_backend.dto.InventoryAnalyticsResponse;
import com.smartbill_backend.service.InventoryAnalyticsService;

import jakarta.validation.constraints.Min;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory/analytics")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class InventoryAnalyticsController {

    private final InventoryAnalyticsService inventoryAnalyticsService;

    public InventoryAnalyticsController(
            InventoryAnalyticsService inventoryAnalyticsService) {

        this.inventoryAnalyticsService = inventoryAnalyticsService;
    }

    // Overall or branch-wise stock summary
    @GetMapping("/summary")
    public InventoryAnalyticsResponse getStockSummary(

            @RequestParam(required = false)
            Long branchId,

            @RequestParam(defaultValue = "5")
            @Min(0)
            Integer threshold) {

        return inventoryAnalyticsService.getStockSummary(
                branchId,
                threshold
        );
    }

    // Low-stock alerts
    @GetMapping("/low-stock")
    public List<BranchStockReportResponse> getLowStockItems(

            @RequestParam(required = false)
            Long branchId,

            @RequestParam(defaultValue = "5")
            @Min(0)
            Integer threshold) {

        return inventoryAnalyticsService.getLowStockItems(
                branchId,
                threshold
        );
    }
}
