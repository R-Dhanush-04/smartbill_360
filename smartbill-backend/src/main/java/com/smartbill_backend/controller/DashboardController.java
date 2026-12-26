
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.BranchDashboardResponse;
import com.smartbill_backend.dto.DashboardResponse;
import com.smartbill_backend.service.DashboardService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // Overall dashboard
    @GetMapping("/summary")
    public DashboardResponse getDashboardSummary() {
        return dashboardService.getDashboardSummary();
    }

    // Branch-wise dashboard
    @GetMapping("/branches")
    public List<BranchDashboardResponse> getBranchDashboard() {
        return dashboardService.getBranchDashboard();
    }
}
