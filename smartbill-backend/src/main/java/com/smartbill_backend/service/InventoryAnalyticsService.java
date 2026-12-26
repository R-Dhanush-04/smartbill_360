
package com.smartbill_backend.service;

import com.smartbill_backend.dto.BranchStockReportResponse;
import com.smartbill_backend.dto.InventoryAnalyticsResponse;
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
public class InventoryAnalyticsService {

    private final BranchInventoryRepository branchInventoryRepository;
    private final BranchRepository branchRepository;
    private final CurrentBusiness currentBusiness;

    public InventoryAnalyticsService(
            BranchInventoryRepository branchInventoryRepository,
            BranchRepository branchRepository,
            CurrentBusiness currentBusiness) {

        this.branchInventoryRepository = branchInventoryRepository;
        this.branchRepository = branchRepository;
        this.currentBusiness = currentBusiness;
    }

    // Overall or branch-wise stock summary
    @Transactional(readOnly = true)
    public InventoryAnalyticsResponse getStockSummary(
            Long branchId,
            Integer lowStockThreshold) {

        validateThreshold(lowStockThreshold);

        Long businessId = currentBusiness.getBusinessId();

        validateBranch(branchId, businessId);

        List<BranchInventory> inventory =
                branchInventoryRepository.findInventoryForAnalytics(
                        businessId,
                        branchId
                );

        List<BranchStockReportResponse> stockItems =
                inventory.stream()
                        .map(item -> mapStockItem(
                                item,
                                lowStockThreshold
                        ))
                        .toList();

        long totalStockUnits = inventory.stream()
                .mapToLong(item ->
                        item.getQuantity() != null
                                ? item.getQuantity()
                                : 0
                )
                .sum();

        long lowStockCount = stockItems.stream()
                .filter(BranchStockReportResponse::isLowStock)
                .count();

        return new InventoryAnalyticsResponse(
                stockItems.size(),
                totalStockUnits,
                lowStockCount,
                stockItems
        );
    }

    // Low-stock alerts
    @Transactional(readOnly = true)
    public List<BranchStockReportResponse> getLowStockItems(
            Long branchId,
            Integer lowStockThreshold) {

        validateThreshold(lowStockThreshold);

        Long businessId = currentBusiness.getBusinessId();

        validateBranch(branchId, businessId);

        List<BranchInventory> inventory =
                branchInventoryRepository.findInventoryForAnalytics(
                        businessId,
                        branchId
                );

        return inventory.stream()
                .filter(item ->
                        item.getQuantity() != null
                                && item.getQuantity() <= lowStockThreshold
                )
                .map(item -> mapStockItem(
                        item,
                        lowStockThreshold
                ))
                .toList();
    }

    private BranchStockReportResponse mapStockItem(
            BranchInventory item,
            Integer threshold) {

        int quantity = item.getQuantity() != null
                ? item.getQuantity()
                : 0;

        return new BranchStockReportResponse(
                item.getBranch().getId(),
                item.getBranch().getName(),
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getProduct().getSku(),
                quantity,
                quantity <= threshold
        );
    }

    private void validateBranch(
            Long branchId,
            Long businessId) {

        if (branchId == null) {
            return;
        }

        if (branchId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid branch ID"
            );
        }

        branchRepository.findByIdAndBusinessIdAndActiveTrue(
                branchId,
                businessId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Branch not found"
        ));
    }

    private void validateThreshold(Integer threshold) {

        if (threshold == null || threshold < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Low stock threshold must be zero or greater"
            );
        }
    }
}
