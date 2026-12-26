
package com.smartbill_backend.service;

import com.smartbill_backend.dto.StockAdjustmentRequest;
import com.smartbill_backend.dto.StockAdjustmentResponse;
import com.smartbill_backend.entity.*;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.StockAdjustmentRepository;
import com.smartbill_backend.repository.StockMovementRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class StockAdjustmentService {

    private final StockAdjustmentRepository adjustmentRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final StockMovementRepository movementRepository;
    private final CurrentBusiness currentBusiness;

    public StockAdjustmentService(
            StockAdjustmentRepository adjustmentRepository,
            BranchInventoryRepository inventoryRepository,
            StockMovementRepository movementRepository,
            CurrentBusiness currentBusiness
    ) {
        this.adjustmentRepository = adjustmentRepository;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
        this.currentBusiness = currentBusiness;
    }

    // CREATE STOCK ADJUSTMENT
    @Transactional
    public StockAdjustmentResponse createAdjustment(
            StockAdjustmentRequest request
    ) {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Business access is required"
            );
        }

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Adjustment request is required"
            );
        }

        if (request.getProductId() == null
                || request.getProductId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid product ID is required"
            );
        }

        if (request.getBranchId() == null
                || request.getBranchId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid branch ID is required"
            );
        }

        if (request.getQuantity() == null
                || request.getQuantity() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity cannot be negative"
            );
        }

        if (request.getMovementType() == null
                || request.getMovementType().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Movement type is required"
            );
        }

        if (request.getNote() == null
                || request.getNote().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Adjustment reason is required"
            );
        }

        if (request.getNote().length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Note cannot exceed 255 characters"
            );
        }

        StockAdjustmentType adjustmentType;

        try {
            adjustmentType = StockAdjustmentType.valueOf(
                    request.getMovementType().trim().toUpperCase()
            );
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Movement type must be IN, OUT or SET_PHYSICAL_COUNT"
            );
        }

        int requestedQuantity = request.getQuantity();

        if (adjustmentType != StockAdjustmentType.SET_PHYSICAL_COUNT
                && requestedQuantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero for IN and OUT"
            );
        }

        // Lock inventory to prevent concurrent stock updates.
        // Business ID ensures tenant isolation.
        BranchInventory inventory = inventoryRepository.findForUpdate(
                businessId,
                request.getBranchId(),
                request.getProductId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Product inventory not found in this branch"
        ));

        int previousStock = inventory.getQuantity();
        int newStock;
        int adjustmentQuantity;

        // Calculate the new stock.
        switch (adjustmentType) {

            case IN -> {
                try {
                    newStock = Math.addExact(
                            previousStock,
                            requestedQuantity
                    );
                } catch (ArithmeticException e) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Stock quantity exceeds the allowed limit"
                    );
                }

                adjustmentQuantity = requestedQuantity;
            }

            case OUT -> {

                if (requestedQuantity > previousStock) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Insufficient stock for OUT adjustment"
                    );
                }

                newStock = previousStock - requestedQuantity;
                adjustmentQuantity = requestedQuantity;
            }

            case SET_PHYSICAL_COUNT -> {

                newStock = requestedQuantity;

                adjustmentQuantity = Math.abs(
                        newStock - previousStock
                );

                if (adjustmentQuantity == 0) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Physical count matches existing stock. No adjustment required"
                    );
                }
            }

            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported adjustment type"
            );
        }

        // Update branch inventory.
        inventory.setQuantity(newStock);
        inventoryRepository.save(inventory);

        // Save stock adjustment history.
        StockAdjustment adjustment = new StockAdjustment();

        adjustment.setBusiness(inventory.getBusiness());
        adjustment.setBranch(inventory.getBranch());
        adjustment.setProduct(inventory.getProduct());
        adjustment.setAdjustmentType(adjustmentType);
        adjustment.setQuantity(adjustmentQuantity);
        adjustment.setPreviousStock(previousStock);
        adjustment.setNewStock(newStock);
        adjustment.setNote(request.getNote().trim());

        StockAdjustment savedAdjustment =
                adjustmentRepository.save(adjustment);

        // Save stock movement history.
        StockMovement movement = new StockMovement();

        movement.setProduct(inventory.getProduct());
        movement.setBranch(inventory.getBranch());

        // All manual stock corrections use ADJUSTMENT movement type.
        movement.setMovementType(StockMovementType.ADJUSTMENT);

        movement.setQuantity(adjustmentQuantity);
        movement.setPreviousStock(previousStock);
        movement.setNewStock(newStock);

        String movementNote =
                "Stock adjustment " + adjustmentType
                        + ": " + request.getNote().trim();

        movement.setNote(movementNote);

        movementRepository.save(movement);

        return new StockAdjustmentResponse(savedAdjustment);
    }

    // GET ALL ADJUSTMENTS
    @Transactional(readOnly = true)
    public List<StockAdjustmentResponse> getAllAdjustments() {

        Long businessId = currentBusiness.getBusinessId();

        return adjustmentRepository
                .findByBusiness_IdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(StockAdjustmentResponse::new)
                .toList();
    }

    // GET SINGLE ADJUSTMENT
    @Transactional(readOnly = true)
    public StockAdjustmentResponse getAdjustmentById(
            Long adjustmentId
    ) {

        Long businessId = currentBusiness.getBusinessId();

        StockAdjustment adjustment = adjustmentRepository
                .findByIdAndBusiness_Id(adjustmentId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock adjustment not found"
                ));

        return new StockAdjustmentResponse(adjustment);
    }

    // GET PRODUCT ADJUSTMENT HISTORY
    @Transactional(readOnly = true)
    public List<StockAdjustmentResponse> getProductAdjustments(
            Long productId
    ) {

        Long businessId = currentBusiness.getBusinessId();

        return adjustmentRepository
                .findByBusiness_IdAndProduct_IdOrderByCreatedAtDesc(
                        businessId,
                        productId
                )
                .stream()
                .map(StockAdjustmentResponse::new)
                .toList();
    }

    // GET BRANCH ADJUSTMENT HISTORY
    @Transactional(readOnly = true)
    public List<StockAdjustmentResponse> getBranchAdjustments(
            Long branchId
    ) {

        Long businessId = currentBusiness.getBusinessId();

        return adjustmentRepository
                .findByBusiness_IdAndBranch_IdOrderByCreatedAtDesc(
                        businessId,
                        branchId
                )
                .stream()
                .map(StockAdjustmentResponse::new)
                .toList();
    }
}
