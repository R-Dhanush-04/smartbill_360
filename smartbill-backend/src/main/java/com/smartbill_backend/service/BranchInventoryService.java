
package com.smartbill_backend.service;

import com.smartbill_backend.dto.BranchInventoryResponse;
import com.smartbill_backend.dto.BranchOpeningStockRequest;
import com.smartbill_backend.entity.*;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.StockMovementRepository;
import com.smartbill_backend.security.CurrentBusiness;
import com.smartbill_backend.dto.PosProductResponse;
import org.springframework.util.StringUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BranchInventoryService {

    private final CurrentBusiness currentBusiness;
    private final BranchRepository branchRepository;
    private final BranchInventoryRepository branchInventoryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ProductService productService;

    public BranchInventoryService(
            CurrentBusiness currentBusiness,
            BranchRepository branchRepository,
            BranchInventoryRepository branchInventoryRepository,
            StockMovementRepository stockMovementRepository,
            ProductService productService) {

        this.currentBusiness = currentBusiness;
        this.branchRepository = branchRepository;
        this.branchInventoryRepository = branchInventoryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.productService = productService;
    }

    @Transactional
    public BranchInventoryResponse initializeOpeningStock(
            Long branchId,
            BranchOpeningStockRequest request) {

        Long businessId = getCurrentBusinessId();

        if (branchId == null || branchId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid branch ID is required"
            );
        }

        if (request == null
                || request.getProductId() == null
                || request.getProductId() <= 0
                || request.getQuantity() == null
                || request.getQuantity() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid product ID and quantity are required"
            );
        }

        Branch branch = branchRepository
                .findByIdAndBusinessIdAndActiveTrue(branchId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found"
                ));

        Product product = productService.getProductEntity(
                request.getProductId()
        );

        if (branchInventoryRepository
                .findByBusiness_IdAndBranch_IdAndProduct_Id(
                        businessId,
                        branchId,
                        product.getId()
                )
                .isPresent()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Opening stock is already initialized for this product and branch"
            );
        }

        BranchInventory inventory = new BranchInventory();

        inventory.setBusiness(branch.getBusiness());
        inventory.setBranch(branch);
        inventory.setProduct(product);
        inventory.setQuantity(request.getQuantity());

        try {
            BranchInventory saved =
                    branchInventoryRepository.saveAndFlush(inventory);

            if (request.getQuantity() > 0) {

                StockMovement movement = new StockMovement();

                movement.setProduct(product);
                movement.setBranch(branch);
                movement.setMovementType(StockMovementType.IN);
                movement.setQuantity(request.getQuantity());
                movement.setPreviousStock(0);
                movement.setNewStock(request.getQuantity());
                movement.setNote(
                        "Opening stock for branch: "
                                + branch.getBranchCode()
                );

                stockMovementRepository.save(movement);
            }

            return BranchInventoryResponse.from(saved);

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inventory already exists for this product and branch"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<BranchInventoryResponse> getBranchInventory(Long branchId) {

        Long businessId = getCurrentBusinessId();

        validateBranchId(branchId);

        branchRepository
                .findByIdAndBusinessIdAndActiveTrue(branchId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found"
                ));

        return branchInventoryRepository
                .findByBusiness_IdAndBranch_IdOrderByProduct_NameAsc(
                        businessId,
                        branchId
                )
                .stream()
                .map(BranchInventoryResponse::from)
                .toList();
    }



    // SEARCH PRODUCTS FOR POS BILLING

    @Transactional(readOnly = true)
    public List<PosProductResponse> searchPosProducts(
            Long branchId,
            String search) {

        Long businessId = getCurrentBusinessId();

        validateBranchId(branchId);

        // Validate selected branch belongs to current business
        branchRepository
                .findByIdAndBusinessIdAndActiveTrue(branchId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found"
                ));

        // Normalize search input
        String normalizedSearch = null;

        if (StringUtils.hasText(search)) {

            normalizedSearch = search.trim();

            if (normalizedSearch.length() > 100) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Search text cannot exceed 100 characters"
                );
            }
        }

        return branchInventoryRepository.searchPosProducts(
                        businessId,
                        branchId,
                        normalizedSearch
                )
                .stream()
                .limit(50)
                .map(PosProductResponse::from)
                .toList();
    }

    // UPDATE BRANCH-WISE MINIMUM STOCK

    @Transactional
    public BranchInventoryResponse updateMinimumStock(
            Long branchId,
            Long productId,
            Integer minimumStock) {

        Long businessId = getCurrentBusinessId();

        validateBranchId(branchId);

        if (productId == null || productId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid product ID is required"
            );
        }

        if (minimumStock == null
                || minimumStock < 0
                || minimumStock > 1000000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum stock must be between 0 and 1000000"
            );
        }

        branchRepository
                .findByIdAndBusinessIdAndActiveTrue(branchId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found"
                ));

        BranchInventory inventory = branchInventoryRepository
                .findForUpdate(businessId, branchId, productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inventory not found for this branch and product"
                ));

        inventory.setMinimumStock(minimumStock);

        BranchInventory saved = branchInventoryRepository.save(inventory);

        return BranchInventoryResponse.from(saved);
    }

    // GET LOW STOCK ALERTS

    @Transactional(readOnly = true)
    public List<BranchInventoryResponse> getLowStockAlerts(Long branchId) {

        Long businessId = getCurrentBusinessId();

        validateBranchId(branchId);

        branchRepository
                .findByIdAndBusinessIdAndActiveTrue(branchId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found"
                ));

        return branchInventoryRepository
                .findLowStockInventory(businessId, branchId)
                .stream()
                .map(BranchInventoryResponse::from)
                .toList();
    }

    private void validateBranchId(Long branchId) {

        if (branchId == null || branchId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid branch ID is required"
            );
        }
    }

    private Long getCurrentBusinessId() {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Business context is not available"
            );
        }

        return businessId;
    }
}
