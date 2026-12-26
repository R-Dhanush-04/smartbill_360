
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.BranchInventoryResponse;
import com.smartbill_backend.dto.BranchOpeningStockRequest;
import com.smartbill_backend.dto.PosProductResponse;
import com.smartbill_backend.service.BranchInventoryService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/branches/{branchId}/inventory")
public class BranchInventoryController {

    private final BranchInventoryService branchInventoryService;

    public BranchInventoryController(
            BranchInventoryService branchInventoryService) {
        this.branchInventoryService = branchInventoryService;
    }

    @PostMapping("/opening-stock")
    @ResponseStatus(HttpStatus.CREATED)
    public BranchInventoryResponse initializeOpeningStock(
            @PathVariable Long branchId,
            @Valid @RequestBody BranchOpeningStockRequest request) {

        return branchInventoryService.initializeOpeningStock(
                branchId, request);
    }

    @GetMapping
    public List<BranchInventoryResponse> getBranchInventory(
            @PathVariable Long branchId) {

        return branchInventoryService.getBranchInventory(branchId);
    }

    // GET LOW STOCK ALERTS
    @GetMapping("/low-stock")
    public List<BranchInventoryResponse> getLowStockAlerts(
            @PathVariable Long branchId) {

        return branchInventoryService.getLowStockAlerts(branchId);
    }

    // UPDATE MINIMUM STOCK
    @PatchMapping("/{productId}/minimum-stock")
    public BranchInventoryResponse updateMinimumStock(
            @PathVariable Long branchId,
            @PathVariable Long productId,
            @RequestParam Integer minimumStock) {

        return branchInventoryService.updateMinimumStock(
                branchId,
                productId,
                minimumStock
        );
    }

    // SEARCH PRODUCTS FOR POS BILLING
    @GetMapping("/pos/products")
    public List<PosProductResponse> searchPosProducts(
            @PathVariable Long branchId,
            @RequestParam(required = false) String search) {

        return branchInventoryService.searchPosProducts(
                branchId,
                search
        );
    }
}
