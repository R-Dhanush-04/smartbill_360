
package com.smartbill_backend.service;

import com.smartbill_backend.dto.StockTransferRequest;
import com.smartbill_backend.dto.StockTransferItemRequest;
import com.smartbill_backend.dto.StockTransferResponse;

import com.smartbill_backend.entity.*;

import com.smartbill_backend.repository.*;

import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class StockTransferService {

    private final CurrentBusiness currentBusiness;
    private final BranchRepository branchRepository;
    private final BranchInventoryRepository branchInventoryRepository;
    private final StockTransferRepository stockTransferRepository;
    private final StockTransferItemRepository stockTransferItemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ProductService productService;
    private final StockValuationService stockValuationService;
    private final StockReservationRepository stockReservationRepository;

    public StockTransferService(
            CurrentBusiness currentBusiness,
            BranchRepository branchRepository,
            BranchInventoryRepository branchInventoryRepository,
            StockTransferRepository stockTransferRepository,
            StockTransferItemRepository stockTransferItemRepository,
            StockMovementRepository stockMovementRepository,
            ProductService productService,
            StockValuationService stockValuationService,
            StockReservationRepository stockReservationRepository
    ) {
        this.currentBusiness = currentBusiness;
        this.branchRepository = branchRepository;
        this.branchInventoryRepository = branchInventoryRepository;
        this.stockTransferRepository = stockTransferRepository;
        this.stockTransferItemRepository = stockTransferItemRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.productService = productService;
        this.stockValuationService = stockValuationService;
        this.stockReservationRepository = stockReservationRepository;
    }

    // GET CURRENT BUSINESS ID
    private Long getBusinessId() {

        if (currentBusiness == null
                || currentBusiness.getBusinessId() == null
                || currentBusiness.getBusinessId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Authenticated business context is required"
            );
        }

        return currentBusiness.getBusinessId();
    }

    // CREATE TRANSFER REQUEST
    @Transactional
    public StockTransferResponse createTransfer(
            StockTransferRequest request
    ) {

        Long businessId = getBusinessId();

        validateTransferRequest(request);

        Long sourceBranchId = request.getSourceBranchId();
        Long destinationBranchId = request.getDestinationBranchId();

        if (sourceBranchId.equals(destinationBranchId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source and destination branches cannot be same"
            );
        }

        Branch sourceBranch = branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        sourceBranchId,
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Source branch not found"
                ));

        Branch destinationBranch = branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        destinationBranchId,
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Destination branch not found"
                ));

        Set<Long> productIds = new HashSet<>();
        List<Product> products = new ArrayList<>();

        for (StockTransferItemRequest itemRequest : request.getItems()) {

            if (itemRequest == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Transfer item cannot be null"
                );
            }

            Long productId = itemRequest.getProductId();
            Integer quantity = itemRequest.getQuantity();

            if (productId == null || productId <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Valid product ID is required"
                );
            }

            if (quantity == null || quantity <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Transfer quantity must be greater than zero"
                );
            }

            if (!productIds.add(productId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate product in transfer request: " + productId
                );
            }

            Product product = productService.getProductEntity(productId);

            if (product.getBusiness() == null
                    || !businessId.equals(product.getBusiness().getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Product does not belong to the current business"
                );
            }

            products.add(product);
        }

        StockTransfer transfer = new StockTransfer();

        transfer.setBusiness(sourceBranch.getBusiness());
        transfer.setSourceBranch(sourceBranch);
        transfer.setDestinationBranch(destinationBranch);
        transfer.setTransferNumber(generateTransferNumber(businessId));
        transfer.setStatus(StockTransferStatus.REQUESTED);
        transfer.setNote(
                request.getNote() == null
                        ? null
                        : request.getNote().trim()
        );

        StockTransfer savedTransfer =
                stockTransferRepository.save(transfer);

        List<StockTransferItem> items = new ArrayList<>();

        for (int i = 0; i < request.getItems().size(); i++) {

            StockTransferItemRequest itemRequest =
                    request.getItems().get(i);

            StockTransferItem item = new StockTransferItem();

            item.setTransfer(savedTransfer);
            item.setProduct(products.get(i));
            item.setRequestedQuantity(itemRequest.getQuantity());
            item.setTransferredUnitCost(BigDecimal.ZERO);

            items.add(item);
        }

        stockTransferItemRepository.saveAll(items);

        return StockTransferResponse.from(savedTransfer, items);
    }

    // GET ALL TRANSFERS
    @Transactional(readOnly = true)
    public Page<StockTransferResponse> getAllTransfers(
            Pageable pageable
    ) {

        Long businessId = getBusinessId();

        if (pageable == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pageable information is required"
            );
        }

        Page<StockTransfer> transfers =
                stockTransferRepository
                        .findByBusiness_IdOrderByRequestedAtDesc(
                                businessId,
                                pageable
                        );

        return transfers.map(transfer ->
                StockTransferResponse.from(
                        transfer,
                        stockTransferItemRepository
                                .findByTransfer_IdOrderByIdAsc(
                                        transfer.getId()
                                )
                )
        );
    }

    // GET SINGLE TRANSFER
    @Transactional(readOnly = true)
    public StockTransferResponse getTransfer(Long transferId) {

        StockTransfer transfer = getTransferEntity(transferId);

        List<StockTransferItem> items =
                stockTransferItemRepository
                        .findByTransfer_IdOrderByIdAsc(transferId);

        return StockTransferResponse.from(transfer, items);
    }

    // APPROVE TRANSFER
    @Transactional
    public StockTransferResponse approveTransfer(Long transferId) {

        StockTransfer transfer = getTransferForUpdate(transferId);

        validateStatus(transfer, StockTransferStatus.REQUESTED);

        transfer.setStatus(StockTransferStatus.APPROVED);
        transfer.setApprovedAt(LocalDateTime.now());

        stockTransferRepository.save(transfer);

        List<StockTransferItem> items =
                stockTransferItemRepository
                        .findByTransfer_IdOrderByIdAsc(transferId);

        return StockTransferResponse.from(transfer, items);
    }

    // REJECT TRANSFER
    @Transactional
    public StockTransferResponse rejectTransfer(
            Long transferId,
            String reason
    ) {

        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rejection reason is required"
            );
        }

        String trimmedReason = reason.trim();

        if (trimmedReason.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rejection reason cannot exceed 500 characters"
            );
        }

        StockTransfer transfer = getTransferForUpdate(transferId);

        validateStatus(transfer, StockTransferStatus.REQUESTED);

        transfer.setStatus(StockTransferStatus.REJECTED);
        transfer.setRejectionReason(trimmedReason);

        stockTransferRepository.save(transfer);

        List<StockTransferItem> items =
                stockTransferItemRepository
                        .findByTransfer_IdOrderByIdAsc(transferId);

        return StockTransferResponse.from(transfer, items);
    }

    // DISPATCH STOCK FROM SOURCE BRANCH
    @Transactional
    public StockTransferResponse dispatchTransfer(Long transferId) {

        StockTransfer transfer = getTransferForUpdate(transferId);

        validateStatus(transfer, StockTransferStatus.APPROVED);

        List<StockTransferItem> items =
                stockTransferItemRepository
                        .findByTransfer_IdOrderByIdAsc(transferId);

        if (items.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transfer has no items"
            );
        }

        Long businessId = getBusinessId();

        LocalDateTime now = LocalDateTime.now();

        for (StockTransferItem item : items) {

            Long productId = item.getProduct().getId();
            Integer requestedQuantity = item.getRequestedQuantity();

            if (requestedQuantity == null || requestedQuantity <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid requested quantity for product: " + productId
                );
            }

            BranchInventory sourceInventory =
                    branchInventoryRepository.findForUpdate(
                            businessId,
                            transfer.getSourceBranch().getId(),
                            productId
                    ).orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Source branch stock is not initialized for product: "
                                    + productId
                    ));

            Integer availableQuantity = sourceInventory.getQuantity();

            if (availableQuantity == null || availableQuantity < 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid source stock for product: " + productId
                );
            }

            int availableStock = availableQuantity;
            int transferQuantity = requestedQuantity;

            // CHECK ACTIVE RESERVATIONS
            Long reservedQuantity =
                    stockReservationRepository.getActiveReservedQuantity(
                            businessId,
                            transfer.getSourceBranch().getId(),
                            productId,
                            StockReservationStatus.ACTIVE,
                            now
                    );

            long activeReserved = reservedQuantity == null
                    ? 0L
                    : reservedQuantity;

            if (activeReserved < 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid active reserved quantity for product: "
                                + productId
                );
            }

            long availableForTransfer =
                    (long) availableStock - activeReserved;

            if (availableForTransfer < transferQuantity) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient available stock after active reservations "
                                + "for product: " + productId
                );
            }

            // REDUCE SOURCE VALUATION
            BigDecimal transferredCost =
                    stockValuationService.transferOut(
                            businessId,
                            transfer.getSourceBranch().getId(),
                            productId,
                            transferQuantity
                    );

            int newStock = availableStock - transferQuantity;

            sourceInventory.setQuantity(newStock);

            branchInventoryRepository.save(sourceInventory);

            item.setDispatchedQuantity(transferQuantity);
            item.setTransferredUnitCost(transferredCost);

            // RECORD TRANSFER OUT MOVEMENT
            saveStockMovement(
                    item.getProduct(),
                    transfer.getSourceBranch(),
                    StockMovementType.TRANSFER_OUT,
                    transferQuantity,
                    availableStock,
                    newStock,
                    "Stock transfer dispatched: "
                            + transfer.getTransferNumber()
                            + " from "
                            + transfer.getSourceBranch().getBranchCode()
            );
        }

        stockTransferItemRepository.saveAll(items);

        transfer.setStatus(StockTransferStatus.DISPATCHED);
        transfer.setDispatchedAt(LocalDateTime.now());

        stockTransferRepository.save(transfer);

        return StockTransferResponse.from(transfer, items);
    }

    // RECEIVE STOCK AT DESTINATION BRANCH
    @Transactional
    public StockTransferResponse receiveTransfer(Long transferId) {

        StockTransfer transfer = getTransferForUpdate(transferId);

        validateStatus(transfer, StockTransferStatus.DISPATCHED);

        List<StockTransferItem> items =
                stockTransferItemRepository
                        .findByTransfer_IdOrderByIdAsc(transferId);

        if (items.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transfer has no items"
            );
        }

        Long businessId = getBusinessId();

        for (StockTransferItem item : items) {

            Product product = item.getProduct();

            Integer dispatchedQuantity = item.getDispatchedQuantity();

            if (dispatchedQuantity == null || dispatchedQuantity <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid dispatched quantity for product: "
                                + product.getId()
                );
            }

            BigDecimal transferredCost = item.getTransferredUnitCost();

            if (transferredCost == null
                    || transferredCost.compareTo(BigDecimal.ZERO) < 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid transferred unit cost for product: "
                                + product.getId()
                );
            }

            int receivedQuantity = dispatchedQuantity;

            Optional<BranchInventory> existingInventory =
                    branchInventoryRepository.findForUpdate(
                            businessId,
                            transfer.getDestinationBranch().getId(),
                            product.getId()
                    );

            BranchInventory destinationInventory;

            if (existingInventory.isPresent()) {

                destinationInventory = existingInventory.get();

            } else {

                destinationInventory = new BranchInventory();

                destinationInventory.setBusiness(transfer.getBusiness());
                destinationInventory.setBranch(
                        transfer.getDestinationBranch()
                );
                destinationInventory.setProduct(product);
                destinationInventory.setQuantity(0);

                // CREATE INVENTORY ROW BEFORE VALUATION UPDATE
                destinationInventory =
                        branchInventoryRepository.saveAndFlush(
                                destinationInventory
                        );
            }

            Integer currentQuantity = destinationInventory.getQuantity();

            if (currentQuantity == null || currentQuantity < 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid destination stock for product: "
                                + product.getId()
                );
            }

            int previousStock = currentQuantity;

            int newStock;

            try {
                newStock = Math.addExact(
                        previousStock,
                        receivedQuantity
                );
            } catch (ArithmeticException exception) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Stock quantity exceeds maximum allowed value for product: "
                                + product.getId()
                );
            }

            // UPDATE DESTINATION VALUATION
            stockValuationService.transferIn(
                    businessId,
                    transfer.getDestinationBranch().getId(),
                    product.getId(),
                    receivedQuantity,
                    transferredCost
            );

            destinationInventory.setQuantity(newStock);

            branchInventoryRepository.save(destinationInventory);

            item.setReceivedQuantity(receivedQuantity);

            // RECORD TRANSFER IN MOVEMENT
            saveStockMovement(
                    product,
                    transfer.getDestinationBranch(),
                    StockMovementType.TRANSFER_IN,
                    receivedQuantity,
                    previousStock,
                    newStock,
                    "Stock transfer received: "
                            + transfer.getTransferNumber()
                            + " at "
                            + transfer.getDestinationBranch().getBranchCode()
            );
        }

        stockTransferItemRepository.saveAll(items);

        transfer.setStatus(StockTransferStatus.RECEIVED);
        transfer.setReceivedAt(LocalDateTime.now());

        stockTransferRepository.save(transfer);

        return StockTransferResponse.from(transfer, items);
    }

    // CANCEL TRANSFER
    @Transactional
    public StockTransferResponse cancelTransfer(Long transferId) {

        StockTransfer transfer = getTransferForUpdate(transferId);

        if (transfer.getStatus() != StockTransferStatus.REQUESTED
                && transfer.getStatus() != StockTransferStatus.APPROVED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only requested or approved transfers can be cancelled"
            );
        }

        transfer.setStatus(StockTransferStatus.CANCELLED);
        transfer.setCancelledAt(LocalDateTime.now());

        stockTransferRepository.save(transfer);

        List<StockTransferItem> items =
                stockTransferItemRepository
                        .findByTransfer_IdOrderByIdAsc(transferId);

        return StockTransferResponse.from(transfer, items);
    }

    // VALIDATE TRANSFER REQUEST
    private void validateTransferRequest(StockTransferRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transfer request is required"
            );
        }

        if (request.getSourceBranchId() == null
                || request.getSourceBranchId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid source branch ID is required"
            );
        }

        if (request.getDestinationBranchId() == null
                || request.getDestinationBranchId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid destination branch ID is required"
            );
        }

        if (request.getNote() != null
                && request.getNote().length() > 500) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Note cannot exceed 500 characters"
            );
        }

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one product is required"
            );
        }
    }

    // COMMON STOCK MOVEMENT
    private void saveStockMovement(
            Product product,
            Branch branch,
            StockMovementType type,
            Integer quantity,
            Integer previousStock,
            Integer newStock,
            String note
    ) {

        StockMovement movement = new StockMovement();

        movement.setProduct(product);
        movement.setBranch(branch);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setPreviousStock(previousStock);
        movement.setNewStock(newStock);
        movement.setNote(note);

        stockMovementRepository.save(movement);
    }

    // GET TRANSFER BY BUSINESS
    private StockTransfer getTransferEntity(Long transferId) {

        validateTransferId(transferId);

        return stockTransferRepository
                .findByIdAndBusiness_Id(
                        transferId,
                        getBusinessId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock transfer not found"
                ));
    }

    // GET TRANSFER WITH PESSIMISTIC LOCK
    private StockTransfer getTransferForUpdate(Long transferId) {

        validateTransferId(transferId);

        return stockTransferRepository
                .findByIdAndBusinessForUpdate(
                        transferId,
                        getBusinessId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock transfer not found"
                ));
    }

    // VALIDATE TRANSFER ID
    private void validateTransferId(Long transferId) {

        if (transferId == null || transferId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid transfer ID is required"
            );
        }
    }

    // VALIDATE TRANSFER STATUS
    private void validateStatus(
            StockTransfer transfer,
            StockTransferStatus expectedStatus
    ) {

        if (transfer.getStatus() != expectedStatus) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid transfer status. Expected: " + expectedStatus
            );
        }
    }

    // GENERATE UNIQUE TRANSFER NUMBER
    private String generateTransferNumber(Long businessId) {

        for (int attempt = 1; attempt <= 5; attempt++) {

            String transferNumber = "ST-" + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 12)
                    .toUpperCase(Locale.ROOT);

            if (!stockTransferRepository
                    .existsByBusiness_IdAndTransferNumber(
                            businessId,
                            transferNumber
                    )) {

                return transferNumber;
            }
        }

        throw new IllegalStateException(
                "Unable to generate a unique transfer number. Please try again"
        );
    }
}
