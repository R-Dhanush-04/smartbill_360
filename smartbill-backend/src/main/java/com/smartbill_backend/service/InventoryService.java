
package com.smartbill_backend.service;

import com.smartbill_backend.dto.StockAdjustmentRequest;
import com.smartbill_backend.dto.StockMovementResponse;

import com.smartbill_backend.entity.Branch;
import com.smartbill_backend.entity.BranchInventory;
import com.smartbill_backend.entity.Product;
import com.smartbill_backend.entity.StockMovement;
import com.smartbill_backend.entity.StockMovementType;
import com.smartbill_backend.entity.StockReservationStatus;
import com.smartbill_backend.repository.StockReservationRepository;
import java.time.LocalDateTime;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.StockMovementRepository;

import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class InventoryService {

    private final ProductService productService;
    private final StockMovementRepository movementRepository;
    private final CurrentBusiness currentBusiness;
    private final BranchRepository branchRepository;
    private final BranchInventoryRepository branchInventoryRepository;
    private final StockReservationRepository reservationRepository;
    public InventoryService(
            ProductService productService,
            StockMovementRepository movementRepository,
            CurrentBusiness currentBusiness,
            BranchRepository branchRepository,
            BranchInventoryRepository branchInventoryRepository, StockReservationRepository reservationRepository
    ) {
        this.productService = productService;
        this.movementRepository = movementRepository;
        this.currentBusiness = currentBusiness;
        this.branchRepository = branchRepository;
        this.branchInventoryRepository = branchInventoryRepository;
        this.reservationRepository = reservationRepository;
    }

    // 1. Manual branch-wise stock IN / OUT
    @Transactional
    public StockMovementResponse adjustStock(
            StockAdjustmentRequest request
    ) {

        if (request == null) {
            throw badRequest("Stock adjustment request is required");
        }

        Long businessId = getCurrentBusinessId();

        validatePositiveId(request.getBranchId(), "branch");
        validatePositiveId(request.getProductId(), "product");

        if (request.getQuantity() == null
                || request.getQuantity() <= 0) {
            throw badRequest("Quantity must be greater than zero");
        }

        if (request.getMovementType() == null
                || request.getMovementType().isBlank()) {
            throw badRequest("Movement type must be IN or OUT");
        }

        StockMovementType type;

        try {
            type = StockMovementType.valueOf(
                    request.getMovementType()
                            .trim()
                            .toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException ex) {
            throw badRequest("Movement type must be IN or OUT");
        }

        if (type != StockMovementType.IN
                && type != StockMovementType.OUT) {
            throw badRequest(
                    "Use IN or OUT for manual stock movements"
            );
        }

        // Validate branch belongs to current business
        Branch branch = branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        request.getBranchId(),
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found or inactive"
                ));

        // Business-scoped product lookup with row lock
        Product product = productService.getProductEntityForUpdate(
                request.getProductId()
        );

        if (product.getBusiness() == null
                || !businessId.equals(product.getBusiness().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found in current business"
            );
        }

        // Lock branch inventory row
        BranchInventory inventory =
                branchInventoryRepository.findForUpdate(
                        businessId,
                        branch.getId(),
                        product.getId()
                ).orElse(null);

        // Create inventory only for stock IN
        if (inventory == null) {

            if (type == StockMovementType.OUT) {
                throw badRequest(
                        "No stock available in this branch"
                );
            }

            inventory = new BranchInventory();
            inventory.setBusiness(product.getBusiness());
            inventory.setBranch(branch);
            inventory.setProduct(product);
            inventory.setQuantity(0);
        }

        Integer quantity = inventory.getQuantity();

        if (quantity == null || quantity < 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Branch stock quantity is invalid"
            );
        }

        int currentStock = quantity;
        int requestedQuantity = request.getQuantity();

        if (type == StockMovementType.OUT) {

            Long reservedQuantity =
                    reservationRepository.getActiveReservedQuantity(
                            businessId,
                            branch.getId(),
                            product.getId(),
                            StockReservationStatus.ACTIVE,
                            LocalDateTime.now()
                    );

            if (reservedQuantity == null) {
                reservedQuantity = 0L;
            }

            long availableStock = currentStock - reservedQuantity;

            if (availableStock < requestedQuantity) {
                throw badRequest(
                        "Insufficient available stock. Some stock is reserved."
                );
            }
        }

        long updatedStock;

        if (type == StockMovementType.IN) {
            updatedStock = (long) currentStock + requestedQuantity;
        } else {
            updatedStock = (long) currentStock - requestedQuantity;
        }

        if (updatedStock > Integer.MAX_VALUE || updatedStock < 0) {
            throw badRequest("Invalid stock quantity");
        }

        int newStock = (int) updatedStock;

        // Update selected branch inventory
        inventory.setQuantity(newStock);
        branchInventoryRepository.save(inventory);

        // Create stock movement history
        StockMovement movement = new StockMovement();

        movement.setProduct(product);
        movement.setBranch(branch);
        movement.setMovementType(type);
        movement.setQuantity(requestedQuantity);
        movement.setPreviousStock(currentStock);
        movement.setNewStock(newStock);

        String note = clean(request.getNote());
        String branchNote = "Branch: " + branch.getBranchCode();

        String finalNote = note == null
                ? branchNote
                : branchNote + " | " + note;

        if (finalNote.length() > 255) {
            throw badRequest("Stock movement note cannot exceed 255 characters");
        }

        movement.setNote(finalNote);

        StockMovement savedMovement =
                movementRepository.save(movement);

        return new StockMovementResponse(savedMovement);
    }

    // 2. All movements of selected business
    @Transactional(readOnly = true)
    public List<StockMovementResponse> getAllMovements() {

        Long businessId = getCurrentBusinessId();

        return movementRepository
                .findByProduct_Business_IdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(StockMovementResponse::new)
                .toList();
    }

    // 3. Branch-wise stock movement history
    @Transactional(readOnly = true)
    public List<StockMovementResponse> getBranchMovements(
            Long branchId
    ) {

        Long businessId = getCurrentBusinessId();

        validatePositiveId(branchId, "branch");

        branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        branchId,
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found or inactive"
                ));

        return movementRepository
                .findByBranch_IdAndProduct_Business_IdOrderByCreatedAtDesc(
                        branchId,
                        businessId
                )
                .stream()
                .map(StockMovementResponse::new)
                .toList();
    }

    // 4. Product + Branch-wise stock movement history
    @Transactional(readOnly = true)
    public List<StockMovementResponse> getProductBranchMovements(
            Long productId,
            Long branchId
    ) {

        Long businessId = getCurrentBusinessId();

        validatePositiveId(productId, "product");
        validatePositiveId(branchId, "branch");

        Product product = productService.getProductEntity(productId);

        if (product.getBusiness() == null
                || !businessId.equals(product.getBusiness().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found in current business"
            );
        }

        branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        branchId,
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found or inactive"
                ));

        return movementRepository
                .findByProduct_IdAndBranch_IdAndProduct_Business_IdOrderByCreatedAtDesc(
                        productId,
                        branchId,
                        businessId
                )
                .stream()
                .map(StockMovementResponse::new)
                .toList();
    }

    // 5. Movements of one product
    @Transactional(readOnly = true)
    public List<StockMovementResponse> getProductMovements(
            Long productId
    ) {

        Long businessId = getCurrentBusinessId();

        validatePositiveId(productId, "product");

        Product product = productService.getProductEntity(productId);

        if (product.getBusiness() == null
                || !businessId.equals(product.getBusiness().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found in current business"
            );
        }

        return movementRepository
                .findByProduct_IdAndProduct_Business_IdOrderByCreatedAtDesc(
                        productId,
                        businessId
                )
                .stream()
                .map(StockMovementResponse::new)
                .toList();
    }

    // 6. Current business validation
    private Long getCurrentBusinessId() {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Valid business login is required"
            );
        }

        return businessId;
    }

    // 7. ID validation
    private void validatePositiveId(Long id, String fieldName) {

        if (id == null || id <= 0) {
            throw badRequest("Valid " + fieldName + " ID is required");
        }
    }

    // 8. Clean optional strings
    private String clean(String value) {

        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    // 9. Bad request exception
    private ResponseStatusException badRequest(String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
