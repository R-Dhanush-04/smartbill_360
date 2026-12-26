
package com.smartbill_backend.service;

import com.smartbill_backend.dto.GoodsReceiptItemRequest;
import com.smartbill_backend.dto.GoodsReceiptRequest;
import com.smartbill_backend.dto.GoodsReceiptResponse;
import com.smartbill_backend.dto.PurchaseResponse;

import com.smartbill_backend.entity.*;

import com.smartbill_backend.repository.GoodsReceiptRepository;
import com.smartbill_backend.repository.PurchaseRepository;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.StockMovementRepository;

import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class GoodsReceiptService {

    private final GoodsReceiptRepository goodsReceiptRepository;
    private final PurchaseRepository purchaseRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final StockMovementRepository movementRepository;
    private final ProductService productService;
    private final StockValuationService stockValuationService;
    private final SupplierLedgerService supplierLedgerService;
    private final CurrentBusiness currentBusiness;

    public GoodsReceiptService(
            GoodsReceiptRepository goodsReceiptRepository,
            PurchaseRepository purchaseRepository,
            BranchInventoryRepository inventoryRepository,
            StockMovementRepository movementRepository,
            ProductService productService,
            StockValuationService stockValuationService,
            SupplierLedgerService supplierLedgerService,
            CurrentBusiness currentBusiness
    ) {
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.purchaseRepository = purchaseRepository;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
        this.productService = productService;
        this.stockValuationService = stockValuationService;
        this.supplierLedgerService = supplierLedgerService;
        this.currentBusiness = currentBusiness;
    }

    // CREATE PARTIAL OR FULL GOODS RECEIPT

    @Transactional
    public GoodsReceiptResponse receiveGoods(
            GoodsReceiptRequest request
    ) {

        validateRequest(request);

        Long businessId = getCurrentBusinessId();

        Purchase purchase = purchaseRepository
                .findByIdAndBusinessIdForUpdate(
                        request.getPurchaseId(),
                        businessId
                )
                .orElseThrow(() -> notFound("Purchase not found"));

        if (purchase.getStatus() == PurchaseStatus.CANCELLED
                || purchase.getStatus() == PurchaseStatus.RECEIVED) {

            throw conflict(
                    "This purchase cannot receive more goods"
            );
        }

        if (purchase.getBranch() == null
                || purchase.getItems() == null
                || purchase.getItems().isEmpty()) {

            throw badRequest("Purchase branch or items are missing");
        }

        Long branchId = purchase.getBranch().getId();

        GoodsReceipt receipt = new GoodsReceipt();

        receipt.setBusiness(purchase.getBusiness());
        receipt.setPurchase(purchase);
        receipt.setBranch(purchase.getBranch());
        receipt.setReceiptNumber(generateReceiptNumber());
        receipt.setNotes(clean(request.getNotes()));

        Set<Long> processedPurchaseItemIds = new HashSet<>();

        for (GoodsReceiptItemRequest itemRequest : request.getItems()) {

            if (itemRequest == null
                    || itemRequest.getPurchaseItemId() == null
                    || itemRequest.getPurchaseItemId() <= 0
                    || itemRequest.getReceivedQuantity() == null) {

                throw badRequest("Invalid goods receipt item");
            }

            Long purchaseItemId = itemRequest.getPurchaseItemId();

            if (!processedPurchaseItemIds.add(purchaseItemId)) {
                throw badRequest(
                        "Duplicate purchase item in receipt request"
                );
            }

            PurchaseItem purchaseItem = purchase.getItems()
                    .stream()
                    .filter(item -> item.getId().equals(purchaseItemId))
                    .findFirst()
                    .orElseThrow(() -> badRequest(
                            "Purchase item does not belong to this purchase"
                    ));

            BigDecimal receivedQuantity =
                    itemRequest.getReceivedQuantity();

            if (receivedQuantity.compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest(
                        "Received quantity must be greater than zero"
                );
            }

            if (receivedQuantity.stripTrailingZeros().scale() > 0) {
                throw badRequest(
                        "Fractional stock quantity is not supported"
                );
            }

            BigDecimal remainingQuantity =
                    purchaseItem.getRemainingQuantity();

            if (receivedQuantity.compareTo(remainingQuantity) > 0) {
                throw conflict(
                        "Received quantity exceeds remaining purchase quantity"
                );
            }

            Product product = productService.getProductEntityForUpdate(
                    purchaseItem.getProduct().getId()
            );

            int quantity;

            try {
                quantity = receivedQuantity.intValueExact();
            } catch (ArithmeticException ex) {
                throw badRequest("Invalid stock quantity");
            }

            Long productId = product.getId();

            // FIND OR CREATE BRANCH INVENTORY

            BranchInventory inventory = inventoryRepository
                    .findForUpdate(
                            businessId,
                            branchId,
                            productId
                    )
                    .orElse(null);

            if (inventory == null) {

                inventory = new BranchInventory();

                inventory.setBusiness(purchase.getBusiness());
                inventory.setBranch(purchase.getBranch());
                inventory.setProduct(product);
                inventory.setQuantity(0);
            }

            int previousStock = inventory.getQuantity() == null
                    ? 0
                    : inventory.getQuantity();

            long updatedStock = (long) previousStock + quantity;

            if (updatedStock > Integer.MAX_VALUE) {
                throw badRequest(
                        "Branch inventory exceeds maximum quantity"
                );
            }

            int newStock = (int) updatedStock;

            inventory.setQuantity(newStock);

            inventoryRepository.save(inventory);

            // CALCULATE NET UNIT COST
            // Recoverable GST is excluded from inventory valuation.

            BigDecimal lineSubtotal = purchaseItem.getQuantity()
                    .multiply(purchaseItem.getUnitCost())
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal netPurchaseValue = lineSubtotal
                    .subtract(purchaseItem.getDiscountAmount())
                    .setScale(2, RoundingMode.HALF_UP);

            if (netPurchaseValue.compareTo(BigDecimal.ZERO) < 0) {
                throw badRequest("Invalid net purchase value");
            }

            BigDecimal netUnitCost = netPurchaseValue.divide(
                    purchaseItem.getQuantity(),
                    4,
                    RoundingMode.HALF_UP
            );

            // UPDATE STOCK VALUATION

            stockValuationService.receiveStock(
                    businessId,
                    branchId,
                    productId,
                    quantity,
                    netUnitCost
            );

            // CREATE STOCK MOVEMENT

            StockMovement movement = new StockMovement();

            movement.setProduct(product);
            movement.setBranch(purchase.getBranch());
            movement.setMovementType(StockMovementType.IN);
            movement.setQuantity(quantity);
            movement.setPreviousStock(previousStock);
            movement.setNewStock(newStock);

            movement.setNote(
                    "Goods received: "
                            + purchase.getPurchaseNumber()
                            + " | GRN: "
                            + receipt.getReceiptNumber()
            );

            movementRepository.save(movement);

            // UPDATE PURCHASE ITEM RECEIVED QUANTITY

            BigDecimal totalReceived = purchaseItem
                    .getReceivedQuantity()
                    .add(receivedQuantity);

            purchaseItem.setReceivedQuantity(totalReceived);

            // CREATE GRN ITEM

            GoodsReceiptItem receiptItem = new GoodsReceiptItem();

            receiptItem.setPurchaseItem(purchaseItem);
            receiptItem.setProduct(product);
            receiptItem.setReceivedQuantity(receivedQuantity);

            receipt.addItem(receiptItem);
        }

        // SAVE GRN AND ITS ITEMS

        GoodsReceipt savedReceipt = goodsReceiptRepository.save(receipt);

        // DETERMINE PURCHASE RECEIPT STATUS

        boolean allItemsReceived = purchase.getItems()
                .stream()
                .allMatch(item ->
                        item.getRemainingQuantity()
                                .compareTo(BigDecimal.ZERO) == 0
                );

        if (allItemsReceived) {

            purchase.setStatus(PurchaseStatus.RECEIVED);

            // Record supplier liability only after full receipt.
            supplierLedgerService.recordPurchase(purchase);

        } else {

            purchase.setStatus(PurchaseStatus.PARTIALLY_RECEIVED);
        }

        purchaseRepository.save(purchase);

        return GoodsReceiptResponse.from(savedReceipt);
    }

    // GET ALL RECEIPTS FOR CURRENT BUSINESS

    @Transactional(readOnly = true)
    public java.util.List<GoodsReceiptResponse> getAllReceipts() {

        Long businessId = getCurrentBusinessId();

        return goodsReceiptRepository
                .findByBusiness_IdOrderByReceivedAtDesc(businessId)
                .stream()
                .map(GoodsReceiptResponse::from)
                .toList();
    }

    // GET RECEIPTS FOR A PURCHASE

    @Transactional(readOnly = true)
    public java.util.List<GoodsReceiptResponse> getReceiptsByPurchase(
            Long purchaseId
    ) {

        if (purchaseId == null || purchaseId <= 0) {
            throw badRequest("Invalid purchase ID");
        }

        Long businessId = getCurrentBusinessId();

        if (!purchaseRepository.findByIdAndBusiness_Id(
                purchaseId,
                businessId
        ).isPresent()) {

            throw notFound("Purchase not found");
        }

        return goodsReceiptRepository
                .findByBusiness_IdAndPurchase_IdOrderByReceivedAtDesc(
                        businessId,
                        purchaseId
                )
                .stream()
                .map(GoodsReceiptResponse::from)
                .toList();
    }

    // GET ONE GRN

    @Transactional(readOnly = true)
    public GoodsReceiptResponse getReceipt(Long receiptId) {

        if (receiptId == null || receiptId <= 0) {
            throw badRequest("Invalid GRN ID");
        }

        Long businessId = getCurrentBusinessId();

        GoodsReceipt receipt = goodsReceiptRepository
                .findByIdAndBusiness_Id(receiptId, businessId)
                .orElseThrow(() -> notFound("Goods receipt not found"));

        return GoodsReceiptResponse.from(receipt);
    }

    // VALIDATE REQUEST

    private void validateRequest(GoodsReceiptRequest request) {

        if (request == null
                || request.getPurchaseId() == null
                || request.getPurchaseId() <= 0) {

            throw badRequest("Valid purchase ID is required");
        }

        if (request.getItems() == null
                || request.getItems().isEmpty()) {

            throw badRequest("At least one receipt item is required");
        }
    }

    // GENERATE GRN NUMBER

    private String generateReceiptNumber() {

        return "GRN-"
                + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);
    }

    private String clean(String value) {

        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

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

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                message
        );
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}
