
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.StockMovementResponse;
import com.smartbill_backend.service.StockMovementService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock-movements")
public class StockMovementController {

    private final StockMovementService stockMovementService;

    public StockMovementController(
            StockMovementService stockMovementService) {

        this.stockMovementService = stockMovementService;
    }

    // GET ALL STOCK MOVEMENTS
    @GetMapping
    public List<StockMovementResponse> getAllMovements() {

        return stockMovementService.getAllMovements();
    }

    // GET PRODUCT-WISE STOCK MOVEMENTS
    @GetMapping("/product/{productId}")
    public List<StockMovementResponse> getProductMovements(
            @PathVariable Long productId) {

        return stockMovementService.getProductMovements(productId);
    }

    // GET BRANCH-WISE STOCK MOVEMENTS
    @GetMapping("/branch/{branchId}")
    public List<StockMovementResponse> getBranchMovements(
            @PathVariable Long branchId) {

        return stockMovementService.getBranchMovements(branchId);
    }

    // GET PRODUCT + BRANCH-WISE STOCK MOVEMENTS
    @GetMapping("/product/{productId}/branch/{branchId}")
    public List<StockMovementResponse> getProductBranchMovements(
            @PathVariable Long productId,
            @PathVariable Long branchId) {

        return stockMovementService.getProductBranchMovements(
                productId,
                branchId
        );
    }
}
