
package com.smartbill_backend.service;

import com.smartbill_backend.dto.PurchaseReturnRequest;
import com.smartbill_backend.dto.PurchaseReturnItemRequest;
import com.smartbill_backend.dto.PurchaseReturnResponse;
import com.smartbill_backend.dto.StockAdjustmentRequest;

import com.smartbill_backend.entity.*;
import com.smartbill_backend.repository.*;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PurchaseReturnService {

    private final PurchaseRepository purchaseRepository;
    private final PurchaseReturnRepository returnRepository;
    private final PurchaseReturnItemRepository returnItemRepository;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final CurrentBusiness currentBusiness;
    private final SupplierLedgerService supplierLedgerService;
    private final StockValuationService stockValuationService;

    public PurchaseReturnService(
            PurchaseRepository purchaseRepository,
            PurchaseReturnRepository returnRepository,
            PurchaseReturnItemRepository returnItemRepository,
            ProductService productService,
            InventoryService inventoryService,
            CurrentBusiness currentBusiness,
            SupplierLedgerService supplierLedgerService,
            StockValuationService stockValuationService
    ) {
        this.purchaseRepository = purchaseRepository;
        this.returnRepository = returnRepository;
        this.returnItemRepository = returnItemRepository;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.currentBusiness = currentBusiness;
        this.supplierLedgerService = supplierLedgerService;
        this.stockValuationService = stockValuationService;
    }

    // CREATE PURCHASE RETURN
    @Transactional
    public PurchaseReturnResponse createReturn(
            PurchaseReturnRequest request
    ) {

        Long businessId = getCurrentBusinessId();

        validateRequest(request);

        // Lock purchase to prevent concurrent returns
        Purchase purchase = purchaseRepository
                .findByIdAndBusinessIdForUpdate(
                        request.getPurchaseId(),
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Purchase not found"
                ));

        if (purchase.getStatus() != PurchaseStatus.RECEIVED) {
            throw badRequest(
                    "Only received purchases can be returned"
            );
        }

        LocalDate returnDate = request.getReturnDate() == null
                ? LocalDate.now()
                : request.getReturnDate();

        if (returnDate.isAfter(LocalDate.now())) {
            throw badRequest(
                    "Return date cannot be in the future"
            );
        }

        if (purchase.getPurchaseDate() != null
                && returnDate.isBefore(purchase.getPurchaseDate())) {
            throw badRequest(
                    "Return date cannot be before purchase date"
            );
        }

        if (purchase.getItems() == null
                || purchase.getItems().isEmpty()) {
            throw badRequest("Purchase has no items to return");
        }

        PurchaseReturn purchaseReturn = new PurchaseReturn();

        purchaseReturn.setPurchase(purchase);
        purchaseReturn.setBusiness(purchase.getBusiness());

        purchaseReturn.setReturnNumber(
                "PR-" + UUID.randomUUID()
                        .toString()
                        .substring(0, 8)
                        .toUpperCase()
        );

        purchaseReturn.setReturnDate(returnDate);
        purchaseReturn.setReason(clean(request.getReason()));

        BigDecimal totalReturnAmount = BigDecimal.ZERO;

        Set<Long> processedPurchaseItemIds = new HashSet<>();

        for (PurchaseReturnItemRequest itemRequest : request.getItems()) {

            if (itemRequest == null
                    || itemRequest.getPurchaseItemId() == null
                    || itemRequest.getPurchaseItemId() <= 0
                    || itemRequest.getQuantity() == null) {

                throw badRequest(
                        "Valid purchase item ID and return quantity are required"
                );
            }

            Long purchaseItemId = itemRequest.getPurchaseItemId();

            if (!processedPurchaseItemIds.add(purchaseItemId)) {
                throw badRequest(
                        "Duplicate purchase item in return request"
                );
            }

            BigDecimal returnQuantity = itemRequest.getQuantity();

            if (returnQuantity.compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest(
                        "Return quantity must be greater than zero"
                );
            }

            // Ensure item belongs to this purchase
            PurchaseItem purchaseItem = purchase.getItems()
                    .stream()
                    .filter(item ->
                            item.getId() != null
                                    && item.getId().equals(purchaseItemId)
                    )
                    .findFirst()
                    .orElseThrow(() -> badRequest(
                            "Purchase item not found in this purchase"
                    ));

            if (purchaseItem.getQuantity() == null
                    || purchaseItem.getQuantity()
                    .compareTo(BigDecimal.ZERO) <= 0) {

                throw badRequest(
                        "Invalid original purchase quantity"
                );
            }

            if (purchaseItem.getTotalAmount() == null
                    || purchaseItem.getTotalAmount()
                    .compareTo(BigDecimal.ZERO) < 0) {

                throw badRequest(
                        "Invalid original purchase item amount"
                );
            }

            // Get previously returned quantity
            BigDecimal alreadyReturnedQuantity =
                    returnItemRepository.getTotalReturnedQuantity(
                            purchaseItemId
                    );

            if (alreadyReturnedQuantity == null) {
                alreadyReturnedQuantity = BigDecimal.ZERO;
            }

            // Get previously returned amount
            BigDecimal alreadyReturnedAmount =
                    returnItemRepository.getTotalReturnedAmount(
                            purchaseItemId
                    );

            if (alreadyReturnedAmount == null) {
                alreadyReturnedAmount = BigDecimal.ZERO;
            }

            BigDecimal remainingQuantity =
                    purchaseItem.getQuantity()
                            .subtract(alreadyReturnedQuantity);

            if (remainingQuantity.compareTo(BigDecimal.ZERO) <= 0
                    || returnQuantity.compareTo(remainingQuantity) > 0) {

                throw badRequest(
                        "Return quantity exceeds remaining purchased quantity"
                );
            }

            // Current inventory supports integer quantities only
            int stockQuantity;

            try {
                stockQuantity = returnQuantity.intValueExact();
            } catch (ArithmeticException ex) {
                throw badRequest(
                        "Fractional return quantity is not supported by current inventory"
                );
            }

            if (stockQuantity <= 0) {
                throw badRequest(
                        "Return quantity must be at least one"
                );
            }

            // Validate previously returned amount
            BigDecimal originalLineTotal =
                    purchaseItem.getTotalAmount();

            BigDecimal remainingLineAmount =
                    originalLineTotal.subtract(alreadyReturnedAmount);

            if (remainingLineAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw badRequest(
                        "Previous return amount exceeds original purchase item amount"
                );
            }

            // Calculate proportional return amount
            BigDecimal itemReturnAmount;

            if (returnQuantity.compareTo(remainingQuantity) == 0) {

                itemReturnAmount = remainingLineAmount;

            } else {

                itemReturnAmount = originalLineTotal
                        .multiply(returnQuantity)
                        .divide(
                                purchaseItem.getQuantity(),
                                2,
                                RoundingMode.HALF_UP
                        );

                if (itemReturnAmount.compareTo(remainingLineAmount) > 0) {
                    itemReturnAmount = remainingLineAmount;
                }
            }

            if (itemReturnAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest(
                        "Return amount must be greater than zero"
                );
            }

            // Get product with business-scoped lock
            Product product = productService.getProductEntityForUpdate(
                    purchaseItem.getProduct().getId()
            );

            // Create purchase return item
            PurchaseReturnItem returnItem = new PurchaseReturnItem();

            returnItem.setPurchaseReturn(purchaseReturn);
            returnItem.setPurchaseItem(purchaseItem);
            returnItem.setProduct(product);
            returnItem.setQuantity(returnQuantity);
            returnItem.setUnitCost(purchaseItem.getUnitCost());
            returnItem.setTotalAmount(itemReturnAmount);

            purchaseReturn.getItems().add(returnItem);

            totalReturnAmount =
                    totalReturnAmount.add(itemReturnAmount);

            // Validate purchase branch
            if (purchase.getBranch() == null
                    || purchase.getBranch().getId() == null) {

                throw badRequest(
                        "Purchase branch is required for stock return"
                );
            }

            Long branchId = purchase.getBranch().getId();
            Long productId = product.getId();

            // Reduce physical stock
            StockAdjustmentRequest stockRequest =
                    new StockAdjustmentRequest();

            stockRequest.setBranchId(branchId);
            stockRequest.setProductId(productId);
            stockRequest.setQuantity(stockQuantity);
            stockRequest.setMovementType("OUT");

            stockRequest.setNote(
                    "Purchase return: "
                            + purchaseReturn.getReturnNumber()
            );

            inventoryService.adjustStock(stockRequest);

            // Reduce valuation using current weighted average cost
            stockValuationService.issueStock(
                    businessId,
                    branchId,
                    productId,
                    stockQuantity
            );
        }

        // Validate total return amount
        if (totalReturnAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest(
                    "Total purchase return amount must be greater than zero"
            );
        }

        BigDecimal previousReturned =
                purchase.getReturnedAmount() == null
                        ? BigDecimal.ZERO
                        : purchase.getReturnedAmount();

        BigDecimal totalPurchaseAmount =
                purchase.getTotalAmount() == null
                        ? BigDecimal.ZERO
                        : purchase.getTotalAmount();

        BigDecimal newReturnedAmount =
                previousReturned.add(totalReturnAmount);

        if (newReturnedAmount.compareTo(totalPurchaseAmount) > 0) {
            throw badRequest(
                    "Total returned amount cannot exceed purchase amount"
            );
        }

        // Save return amount
        purchaseReturn.setTotalAmount(totalReturnAmount);

        // Mark return completed
        purchaseReturn.setStatus("COMPLETED");

        // Update purchase returned amount
        purchase.setReturnedAmount(newReturnedAmount);

        purchaseRepository.save(purchase);

        PurchaseReturn savedReturn =
                returnRepository.save(purchaseReturn);

        // Record purchase return as DEBIT in supplier ledger
        supplierLedgerService.recordPurchaseReturn(savedReturn);

        return PurchaseReturnResponse.from(savedReturn);
    }

    // GET ALL PURCHASE RETURNS
    @Transactional(readOnly = true)
    public List<PurchaseReturnResponse> getAllReturns() {

        Long businessId = getCurrentBusinessId();

        return returnRepository
                .findByBusiness_IdOrderByReturnDateDesc(businessId)
                .stream()
                .map(PurchaseReturnResponse::from)
                .toList();
    }

    // GET RETURNS BY PURCHASE
    @Transactional(readOnly = true)
    public List<PurchaseReturnResponse> getReturnsByPurchase(
            Long purchaseId
    ) {

        Long businessId = getCurrentBusinessId();

        if (purchaseId == null || purchaseId <= 0) {
            throw badRequest("Invalid purchase ID");
        }

        purchaseRepository.findByIdAndBusiness_Id(
                        purchaseId,
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Purchase not found"
                ));

        return returnRepository
                .findByPurchase_IdOrderByReturnDateDesc(purchaseId)
                .stream()
                .map(PurchaseReturnResponse::from)
                .toList();
    }

    // VALIDATE REQUEST
    private void validateRequest(PurchaseReturnRequest request) {

        if (request == null
                || request.getPurchaseId() == null
                || request.getPurchaseId() <= 0
                || request.getItems() == null
                || request.getItems().isEmpty()) {

            throw badRequest(
                    "Valid purchase and return items are required"
            );
        }
    }

    // CURRENT BUSINESS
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

    // CLEAN OPTIONAL STRING
    private String clean(String value) {

        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    // BAD REQUEST
    private ResponseStatusException badRequest(String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
