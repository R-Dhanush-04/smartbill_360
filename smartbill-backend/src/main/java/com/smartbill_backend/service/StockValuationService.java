
package com.smartbill_backend.service;

import com.smartbill_backend.entity.BranchInventory;
import com.smartbill_backend.entity.StockValuation;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.StockValuationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class StockValuationService {

    private static final int COST_SCALE = 4;
    private static final int VALUE_SCALE = 2;

    private final StockValuationRepository valuationRepository;
    private final BranchInventoryRepository inventoryRepository;

    public StockValuationService(
            StockValuationRepository valuationRepository,
            BranchInventoryRepository inventoryRepository
    ) {
        this.valuationRepository = valuationRepository;
        this.inventoryRepository = inventoryRepository;
    }

    // RECEIVE STOCK
    @Transactional
    public StockValuation receiveStock(
            Long businessId,
            Long branchId,
            Long productId,
            Integer quantity,
            BigDecimal unitCost
    ) {

        validateIds(businessId, branchId, productId);
        validateQuantity(quantity);
        validateCost(unitCost);

        unitCost = unitCost.setScale(
                COST_SCALE,
                RoundingMode.HALF_UP
        );

        BranchInventory inventory = getInventoryForUpdate(
                businessId,
                branchId,
                productId
        );

        StockValuation valuation = getOrCreateValuation(inventory);

        // Validate before reading existing values.
        validateValuation(valuation);

        int oldQuantity = valuation.getQuantity();
        BigDecimal oldValue = valuation.getTotalValue();

        int newQuantity;

        try {
            newQuantity = Math.addExact(oldQuantity, quantity);
        } catch (ArithmeticException ex) {
            throw badRequest("Stock quantity exceeds the allowed limit");
        }

        BigDecimal incomingValue = unitCost
                .multiply(BigDecimal.valueOf(quantity))
                .setScale(VALUE_SCALE, RoundingMode.HALF_UP);

        BigDecimal newTotalValue = oldValue
                .add(incomingValue)
                .setScale(VALUE_SCALE, RoundingMode.HALF_UP);

        BigDecimal newAverageCost = newTotalValue.divide(
                BigDecimal.valueOf(newQuantity),
                COST_SCALE,
                RoundingMode.HALF_UP
        );

        valuation.setQuantity(newQuantity);
        valuation.setTotalValue(newTotalValue);
        valuation.setAverageUnitCost(newAverageCost);

        return valuationRepository.save(valuation);
    }

    // ISSUE STOCK
    @Transactional
    public BigDecimal issueStock(
            Long businessId,
            Long branchId,
            Long productId,
            Integer quantity
    ) {

        validateIds(businessId, branchId, productId);
        validateQuantity(quantity);

        // Always lock inventory before valuation.
        BranchInventory inventory = getInventoryForUpdate(
                businessId,
                branchId,
                productId
        );

        StockValuation valuation = valuationRepository
                .findForUpdate(businessId, branchId, productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock valuation not found for this branch and product"
                ));

        validateValuation(valuation);

        int availableQuantity = valuation.getQuantity();

        if (inventory.getQuantity() == null
                || inventory.getQuantity() < quantity) {

            throw badRequest("Insufficient physical stock");
        }

        if (availableQuantity < quantity) {
            throw badRequest("Insufficient valued stock for this operation");
        }

        BigDecimal currentValue = valuation.getTotalValue();
        BigDecimal issueUnitCost = valuation.getAverageUnitCost();

        int remainingQuantity = availableQuantity - quantity;

        BigDecimal issueValue;

        if (remainingQuantity == 0) {

            // Consume the complete remaining value.
            issueValue = currentValue;

        } else {

            // Allocate value proportionally.
            issueValue = currentValue
                    .multiply(BigDecimal.valueOf(quantity))
                    .divide(
                            BigDecimal.valueOf(availableQuantity),
                            VALUE_SCALE,
                            RoundingMode.HALF_UP
                    );
        }

        BigDecimal remainingValue = currentValue
                .subtract(issueValue)
                .setScale(VALUE_SCALE, RoundingMode.HALF_UP);

        if (remainingValue.compareTo(BigDecimal.ZERO) < 0) {
            throw badRequest("Stock valuation cannot become negative");
        }

        BigDecimal remainingAverageCost =
                remainingQuantity == 0
                        ? BigDecimal.ZERO.setScale(COST_SCALE)
                        : remainingValue.divide(
                        BigDecimal.valueOf(remainingQuantity),
                        COST_SCALE,
                        RoundingMode.HALF_UP
                );

        valuation.setQuantity(remainingQuantity);
        valuation.setTotalValue(remainingValue);
        valuation.setAverageUnitCost(remainingAverageCost);

        valuationRepository.save(valuation);

        return issueUnitCost;
    }

    // RECEIVE TRANSFERRED STOCK
    @Transactional
    public StockValuation receiveTransferredStock(
            Long businessId,
            Long branchId,
            Long productId,
            Integer quantity,
            BigDecimal transferredUnitCost
    ) {

        return receiveStock(
                businessId,
                branchId,
                productId,
                quantity,
                transferredUnitCost
        );
    }

    // TRANSFER OUT
    @Transactional
    public BigDecimal transferOut(
            Long businessId,
            Long branchId,
            Long productId,
            int quantity
    ) {

        return issueStock(
                businessId,
                branchId,
                productId,
                quantity
        );
    }

    // TRANSFER IN
    @Transactional
    public void transferIn(
            Long businessId,
            Long branchId,
            Long productId,
            int quantity,
            BigDecimal transferredUnitCost
    ) {

        receiveTransferredStock(
                businessId,
                branchId,
                productId,
                quantity,
                transferredUnitCost
        );
    }

    // GET VALUATION
    @Transactional(readOnly = true)
    public StockValuation getValuation(
            Long businessId,
            Long branchId,
            Long productId
    ) {

        validateIds(businessId, branchId, productId);

        return valuationRepository
                .findByBusiness_IdAndBranch_IdAndProduct_Id(
                        businessId,
                        branchId,
                        productId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock valuation not found"
                ));
    }

    // GET OR CREATE VALUATION
    private StockValuation getOrCreateValuation(
            BranchInventory inventory
    ) {

        return valuationRepository.findForUpdate(
                inventory.getBusiness().getId(),
                inventory.getBranch().getId(),
                inventory.getProduct().getId()
        ).orElseGet(() -> {

            StockValuation valuation = new StockValuation();

            valuation.setBusiness(inventory.getBusiness());
            valuation.setBranch(inventory.getBranch());
            valuation.setProduct(inventory.getProduct());

            valuation.setQuantity(0);

            valuation.setAverageUnitCost(
                    BigDecimal.ZERO.setScale(COST_SCALE)
            );

            valuation.setTotalValue(
                    BigDecimal.ZERO.setScale(VALUE_SCALE)
            );

            return valuationRepository.save(valuation);
        });
    }

    // LOCK INVENTORY
    private BranchInventory getInventoryForUpdate(
            Long businessId,
            Long branchId,
            Long productId
    ) {

        return inventoryRepository
                .findForUpdate(businessId, branchId, productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch inventory not found"
                ));
    }

    // VALIDATE VALUATION
    private void validateValuation(StockValuation valuation) {

        if (valuation == null
                || valuation.getQuantity() == null
                || valuation.getTotalValue() == null
                || valuation.getAverageUnitCost() == null) {

            throw badRequest(
                    "Existing stock valuation data is invalid"
            );
        }

        if (valuation.getQuantity() < 0
                || valuation.getTotalValue().compareTo(BigDecimal.ZERO) < 0
                || valuation.getAverageUnitCost().compareTo(BigDecimal.ZERO) < 0) {

            throw badRequest(
                    "Existing stock valuation data is invalid"
            );
        }

        if (valuation.getQuantity() == 0
                && (valuation.getTotalValue().compareTo(BigDecimal.ZERO) != 0
                || valuation.getAverageUnitCost().compareTo(BigDecimal.ZERO) != 0)) {

            throw badRequest(
                    "Zero stock quantity must have zero valuation"
            );
        }
    }

    // VALIDATE COST
    private void validateCost(BigDecimal unitCost) {

        if (unitCost == null
                || unitCost.compareTo(BigDecimal.ZERO) < 0) {

            throw badRequest("Valid unit cost is required");
        }
    }

    // VALIDATE IDS
    private void validateIds(
            Long businessId,
            Long branchId,
            Long productId
    ) {

        if (businessId == null || businessId <= 0
                || branchId == null || branchId <= 0
                || productId == null || productId <= 0) {

            throw badRequest(
                    "Valid business, branch and product IDs are required"
            );
        }
    }

    // VALIDATE QUANTITY
    private void validateQuantity(Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw badRequest(
                    "Quantity must be greater than zero"
            );
        }
    }

    // BAD REQUEST
    private ResponseStatusException badRequest(String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
