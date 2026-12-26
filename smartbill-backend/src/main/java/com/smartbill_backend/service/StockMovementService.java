
package com.smartbill_backend.service;

import com.smartbill_backend.dto.StockMovementResponse;
import com.smartbill_backend.entity.StockMovement;
import com.smartbill_backend.repository.StockMovementRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StockMovementService {

    private final StockMovementRepository stockMovementRepository;
    private final CurrentBusiness currentBusiness;

    public StockMovementService(
            StockMovementRepository stockMovementRepository,
            CurrentBusiness currentBusiness) {

        this.stockMovementRepository = stockMovementRepository;
        this.currentBusiness = currentBusiness;
    }

    // GET ALL STOCK MOVEMENTS
    public List<StockMovementResponse> getAllMovements() {

        Long businessId = getCurrentBusinessId();

        return stockMovementRepository
                .findByProduct_Business_IdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(StockMovementResponse::new)
                .toList();
    }

    // GET PRODUCT-WISE STOCK MOVEMENTS
    public List<StockMovementResponse> getProductMovements(
            Long productId) {

        Long businessId = getCurrentBusinessId();

        validateId(productId, "Product");

        return stockMovementRepository
                .findByProduct_IdAndProduct_Business_IdOrderByCreatedAtDesc(
                        productId,
                        businessId
                )
                .stream()
                .map(StockMovementResponse::new)
                .toList();
    }

    // GET BRANCH-WISE STOCK MOVEMENTS
    public List<StockMovementResponse> getBranchMovements(
            Long branchId) {

        Long businessId = getCurrentBusinessId();

        validateId(branchId, "Branch");

        return stockMovementRepository
                .findByBranch_IdAndProduct_Business_IdOrderByCreatedAtDesc(
                        branchId,
                        businessId
                )
                .stream()
                .map(StockMovementResponse::new)
                .toList();
    }

    // GET PRODUCT + BRANCH-WISE STOCK MOVEMENTS
    public List<StockMovementResponse> getProductBranchMovements(
            Long productId,
            Long branchId) {

        Long businessId = getCurrentBusinessId();

        validateId(productId, "Product");
        validateId(branchId, "Branch");

        return stockMovementRepository
                .findByProduct_IdAndBranch_IdAndProduct_Business_IdOrderByCreatedAtDesc(
                        productId,
                        branchId,
                        businessId
                )
                .stream()
                .map(StockMovementResponse::new)
                .toList();
    }

    // VALIDATE CURRENT BUSINESS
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

    // VALIDATE ID
    private void validateId(Long id, String fieldName) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid " + fieldName + " ID"
            );
        }
    }
}
