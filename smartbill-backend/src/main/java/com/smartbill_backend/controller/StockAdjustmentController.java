
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.StockAdjustmentRequest;
import com.smartbill_backend.dto.StockAdjustmentResponse;
import com.smartbill_backend.service.StockAdjustmentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock-adjustments")
@Validated
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class StockAdjustmentController {

    private final StockAdjustmentService adjustmentService;

    public StockAdjustmentController(
            StockAdjustmentService adjustmentService
    ) {
        this.adjustmentService = adjustmentService;
    }

    // CREATE STOCK ADJUSTMENT
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockAdjustmentResponse createAdjustment(
            @Valid @RequestBody StockAdjustmentRequest request
    ) {
        return adjustmentService.createAdjustment(request);
    }

    // GET ALL ADJUSTMENTS
    @GetMapping
    public List<StockAdjustmentResponse> getAllAdjustments() {

        return adjustmentService.getAllAdjustments();
    }

    // GET ADJUSTMENT BY ID
    @GetMapping("/{adjustmentId}")
    public StockAdjustmentResponse getAdjustmentById(
            @PathVariable @Positive Long adjustmentId
    ) {

        return adjustmentService.getAdjustmentById(adjustmentId);
    }

    // GET ADJUSTMENTS BY PRODUCT
    @GetMapping("/product/{productId}")
    public List<StockAdjustmentResponse> getProductAdjustments(
            @PathVariable @Positive Long productId
    ) {

        return adjustmentService.getProductAdjustments(productId);
    }

    // GET ADJUSTMENTS BY BRANCH
    @GetMapping("/branch/{branchId}")
    public List<StockAdjustmentResponse> getBranchAdjustments(
            @PathVariable @Positive Long branchId
    ) {

        return adjustmentService.getBranchAdjustments(branchId);
    }
}
