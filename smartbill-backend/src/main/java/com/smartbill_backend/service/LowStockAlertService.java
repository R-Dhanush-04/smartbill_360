
package com.smartbill_backend.service;

import com.smartbill_backend.dto.LowStockAlertResponse;
import com.smartbill_backend.entity.BranchInventory;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class LowStockAlertService {

    private final CurrentBusiness currentBusiness;
    private final BranchInventoryRepository branchInventoryRepository;
    private final BranchRepository branchRepository;

    public LowStockAlertService(
            CurrentBusiness currentBusiness,
            BranchInventoryRepository branchInventoryRepository,
            BranchRepository branchRepository) {

        this.currentBusiness = currentBusiness;
        this.branchInventoryRepository = branchInventoryRepository;
        this.branchRepository = branchRepository;
    }


    @Transactional(readOnly = true)
    public List<LowStockAlertResponse> getLowStockAlerts(
            Long branchId,
            Integer minimumStock) {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Business context is not available"
            );
        }

        if (minimumStock == null
                || minimumStock <= 0
                || minimumStock > 1000000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum stock must be between 1 and 1000000"
            );
        }

        if (branchId != null) {
            if (branchId <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Valid branch ID is required"
                );
            }

            branchRepository
                    .findByIdAndBusinessIdAndActiveTrue(
                            branchId, businessId
                    )
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Branch not found"
                    ));
        }

        return branchInventoryRepository
                .findInventoryForAnalytics(businessId, branchId)
                .stream()
                .filter(item -> item.getQuantity() <= minimumStock)
                .map(item -> buildAlert(item, minimumStock))
                .toList();
    }

    private LowStockAlertResponse buildAlert(
            BranchInventory inventory,
            Integer minimumStock) {

        Integer currentStock = inventory.getQuantity();

        String alertStatus;

        if (currentStock == 0) {
            alertStatus = "OUT_OF_STOCK";
        } else if (currentStock <= minimumStock / 2) {
            alertStatus = "CRITICAL";
        } else {
            alertStatus = "LOW_STOCK";
        }

        int targetStock = minimumStock * 2;

        int suggestedReorderQuantity =
                Math.max(0, targetStock - currentStock);

        return new LowStockAlertResponse(
                inventory.getBranch().getId(),
                inventory.getBranch().getName(),
                inventory.getProduct().getId(),
                inventory.getProduct().getName(),
                currentStock,
                minimumStock,
                suggestedReorderQuantity,
                alertStatus
        );
    }

}
