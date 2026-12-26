
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.StockAdjustmentRequest;
import com.smartbill_backend.dto.StockMovementResponse;
import com.smartbill_backend.service.InventoryService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/adjust")
    public ResponseEntity<StockMovementResponse> adjustStock(
            @Valid @RequestBody StockAdjustmentRequest request) {

        return ResponseEntity.ok(inventoryService.adjustStock(request));
    }

    @GetMapping("/movements")
    public ResponseEntity<List<StockMovementResponse>> getAllMovements() {

        return ResponseEntity.ok(inventoryService.getAllMovements());
    }

    @GetMapping("/movements/product/{productId}")
    public ResponseEntity<List<StockMovementResponse>> getProductMovements(
            @PathVariable Long productId) {

        return ResponseEntity.ok(
                inventoryService.getProductMovements(productId));
    }

    // Branch-wise stock movements
    @GetMapping("/movements/branch/{branchId}")
    public ResponseEntity<List<StockMovementResponse>> getBranchMovements(
            @PathVariable Long branchId) {

        return ResponseEntity.ok(
                inventoryService.getBranchMovements(branchId));
    }

    // Product + Branch-wise stock movements
    @GetMapping("/movements/product/{productId}/branch/{branchId}")
    public ResponseEntity<List<StockMovementResponse>> getProductBranchMovements(
            @PathVariable Long productId,
            @PathVariable Long branchId) {

        return ResponseEntity.ok(
                inventoryService.getProductBranchMovements(
                        productId, branchId));
    }
}
