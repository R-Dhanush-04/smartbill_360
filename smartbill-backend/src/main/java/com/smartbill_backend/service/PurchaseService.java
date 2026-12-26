
package com.smartbill_backend.service;

import com.smartbill_backend.dto.PurchaseItemRequest;
import com.smartbill_backend.dto.PurchaseRequest;
import com.smartbill_backend.dto.PurchaseResponse;

import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.Branch;
import com.smartbill_backend.entity.BranchInventory;
import com.smartbill_backend.entity.Purchase;
import com.smartbill_backend.entity.PurchaseItem;
import com.smartbill_backend.entity.PurchaseStatus;
import com.smartbill_backend.entity.Product;
import com.smartbill_backend.entity.Supplier;
import com.smartbill_backend.entity.StockMovement;
import com.smartbill_backend.entity.StockMovementType;

import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.PurchaseRepository;
import com.smartbill_backend.repository.SupplierRepository;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.StockMovementRepository;

import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final SupplierRepository supplierRepository;
    private final BusinessRepository businessRepository;
    private final ProductService productService;
    private final BranchRepository branchRepository;
    private final BranchInventoryRepository branchInventoryRepository;
    private final StockMovementRepository movementRepository;
    private final CurrentBusiness currentBusiness;
    private final SupplierLedgerService supplierLedgerService;
    private final StockValuationService stockValuationService;

    public PurchaseService(
            PurchaseRepository purchaseRepository,
            SupplierRepository supplierRepository,
            BusinessRepository businessRepository,
            ProductService productService,
            BranchRepository branchRepository,
            BranchInventoryRepository branchInventoryRepository,
            StockMovementRepository movementRepository,
            CurrentBusiness currentBusiness,
            SupplierLedgerService supplierLedgerService,
            StockValuationService stockValuationService
    ) {
        this.purchaseRepository = purchaseRepository;
        this.supplierRepository = supplierRepository;
        this.businessRepository = businessRepository;
        this.productService = productService;
        this.branchRepository = branchRepository;
        this.branchInventoryRepository = branchInventoryRepository;
        this.movementRepository = movementRepository;
        this.currentBusiness = currentBusiness;
        this.supplierLedgerService = supplierLedgerService;
        this.stockValuationService = stockValuationService;
    }

    // CREATE PURCHASE

    @Transactional
    public PurchaseResponse createPurchase(PurchaseRequest request) {

        Long businessId = getCurrentBusinessId();

        if (request == null
                || request.getItems() == null
                || request.getItems().isEmpty()) {

            throw badRequest("Purchase items are required");
        }

        if (request.getSupplierId() == null
                || request.getSupplierId() <= 0) {

            throw badRequest("Valid supplier ID is required");
        }

        if (request.getBranchId() == null
                || request.getBranchId() <= 0) {

            throw badRequest("Valid branch ID is required");
        }

        if (request.getPurchaseDate() == null) {
            throw badRequest("Purchase date is required");
        }

        if (request.getDueDate() != null
                && request.getDueDate().isBefore(request.getPurchaseDate())) {

            throw badRequest("Due date cannot be before purchase date");
        }

        Business business = businessRepository
                .findByIdAndActiveTrue(businessId)
                .orElseThrow(() -> notFound(
                        "Business not found or inactive"
                ));

        Supplier supplier = supplierRepository
                .findByIdAndBusiness_IdAndActiveTrue(
                        request.getSupplierId(),
                        businessId
                )
                .orElseThrow(() -> notFound("Supplier not found"));

        Branch branch = branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        request.getBranchId(),
                        businessId
                )
                .orElseThrow(() -> notFound(
                        "Branch not found or inactive"
                ));

        Purchase purchase = new Purchase();

        purchase.setBusiness(business);
        purchase.setSupplier(supplier);
        purchase.setBranch(branch);
        purchase.setPurchaseNumber(generatePurchaseNumber());

        purchase.setSupplierInvoiceNumber(
                clean(request.getSupplierInvoiceNumber())
        );

        purchase.setPurchaseDate(request.getPurchaseDate());
        purchase.setDueDate(request.getDueDate());
        purchase.setNotes(clean(request.getNotes()));

        purchase.setStatus(PurchaseStatus.DRAFT);
        purchase.setPaidAmount(BigDecimal.ZERO);
        purchase.setReturnedAmount(BigDecimal.ZERO);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal taxAmount = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;

        List<PurchaseItem> purchaseItems = new ArrayList<>();

        for (PurchaseItemRequest itemRequest : request.getItems()) {

            validateItemRequest(itemRequest);

            Product product = productService.getProductEntityForUpdate(
                    itemRequest.getProductId()
            );

            BigDecimal quantity = itemRequest.getQuantity();

            // Branch inventory currently uses Integer quantity.
            if (quantity.stripTrailingZeros().scale() > 0) {

                throw badRequest(
                        "Fractional purchase quantity is not supported for product: "
                                + product.getName()
                );
            }

            BigDecimal unitCost = itemRequest.getUnitCost()
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal lineSubtotal = quantity
                    .multiply(unitCost)
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal lineDiscount = itemRequest.getDiscountAmount()
                    .setScale(2, RoundingMode.HALF_UP);

            if (lineDiscount.compareTo(lineSubtotal) > 0) {
                throw badRequest(
                        "Discount cannot exceed item subtotal for product: "
                                + product.getName()
                );
            }

            // GST is calculated after discount.
            BigDecimal taxableAmount = lineSubtotal.subtract(lineDiscount);

            BigDecimal lineTax = taxableAmount
                    .multiply(itemRequest.getTaxPercentage())
                    .divide(
                            new BigDecimal("100"),
                            2,
                            RoundingMode.HALF_UP
                    );

            PurchaseItem purchaseItem = new PurchaseItem();

            purchaseItem.setPurchase(purchase);
            purchaseItem.setProduct(product);
            purchaseItem.setQuantity(quantity);
            purchaseItem.setUnitCost(unitCost);
            purchaseItem.setTaxPercentage(
                    itemRequest.getTaxPercentage()
            );
            purchaseItem.setDiscountAmount(lineDiscount);

            purchaseItems.add(purchaseItem);

            subtotal = subtotal.add(lineSubtotal);
            taxAmount = taxAmount.add(lineTax);
            discountAmount = discountAmount.add(lineDiscount);
        }

        BigDecimal totalAmount = subtotal
                .add(taxAmount)
                .subtract(discountAmount)
                .setScale(2, RoundingMode.HALF_UP);

        purchase.setItems(purchaseItems);
        purchase.setSubtotal(subtotal);
        purchase.setTaxAmount(taxAmount);
        purchase.setDiscountAmount(discountAmount);
        purchase.setTotalAmount(totalAmount);

        Purchase savedPurchase = purchaseRepository.save(purchase);

        return PurchaseResponse.from(savedPurchase);
    }

    // GET ALL PURCHASES

    @Transactional(readOnly = true)
    public List<PurchaseResponse> getAllPurchases() {

        Long businessId = getCurrentBusinessId();

        return purchaseRepository
                .findByBusiness_IdOrderByPurchaseDateDesc(businessId)
                .stream()
                .map(PurchaseResponse::from)
                .toList();
    }

    // GET PURCHASE BY ID

    @Transactional(readOnly = true)
    public PurchaseResponse getPurchaseById(Long purchaseId) {

        return PurchaseResponse.from(
                getPurchaseEntity(purchaseId)
        );
    }

    // DIRECT PURCHASE RECEIVING DISABLED
    // USE GOODS RECEIPT NOTE API

    @Transactional
    public PurchaseResponse receivePurchase(Long purchaseId) {

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Direct purchase receiving is disabled. "
                        + "Use the Goods Receipt Note API instead."
        );
    }

    // FILTER AND PAGINATE PURCHASES

    @Transactional(readOnly = true)
    public Page<PurchaseResponse> filterPurchases(
            String search,
            Long supplierId,
            PurchaseStatus status,
            LocalDate fromDate,
            LocalDate toDate,
            Pageable pageable
    ) {

        Long businessId = getCurrentBusinessId();

        if (pageable == null || pageable.getPageSize() <= 0) {
            throw badRequest("Invalid pagination details");
        }

        if (supplierId != null && supplierId <= 0) {
            throw badRequest("Invalid supplier ID");
        }

        if (fromDate != null && toDate != null
                && toDate.isBefore(fromDate)) {

            throw badRequest("To date cannot be before from date");
        }

        String keyword = search == null
                ? ""
                : search.trim().toLowerCase(Locale.ROOT);

        List<Purchase> filtered = purchaseRepository
                .findByBusiness_IdOrderByPurchaseDateDesc(businessId)
                .stream()

                .filter(p -> supplierId == null
                        || p.getSupplier().getId().equals(supplierId))

                .filter(p -> status == null
                        || p.getStatus() == status)

                .filter(p -> fromDate == null
                        || (p.getPurchaseDate() != null
                        && !p.getPurchaseDate().isBefore(fromDate)))

                .filter(p -> toDate == null
                        || (p.getPurchaseDate() != null
                        && !p.getPurchaseDate().isAfter(toDate)))

                .filter(p -> keyword.isEmpty()
                        || (p.getPurchaseNumber() != null
                        && p.getPurchaseNumber()
                        .toLowerCase(Locale.ROOT)
                        .contains(keyword))

                        || (p.getSupplierInvoiceNumber() != null
                        && p.getSupplierInvoiceNumber()
                        .toLowerCase(Locale.ROOT)
                        .contains(keyword))

                        || (p.getSupplier().getName() != null
                        && p.getSupplier().getName()
                        .toLowerCase(Locale.ROOT)
                        .contains(keyword))
                )

                .sorted(
                        Comparator.comparing(
                                Purchase::getPurchaseDate,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder()
                                )
                        )
                )
                .toList();

        long offset = pageable.getOffset();

        int start = (int) Math.min(offset, filtered.size());

        int end = (int) Math.min(
                (long) start + pageable.getPageSize(),
                filtered.size()
        );

        List<PurchaseResponse> content = filtered
                .subList(start, end)
                .stream()
                .map(PurchaseResponse::from)
                .toList();

        return new PageImpl<>(
                content,
                pageable,
                filtered.size()
        );
    }

    // CANCEL DRAFT PURCHASE

    @Transactional
    public PurchaseResponse cancelPurchase(Long purchaseId) {

        Purchase purchase = getPurchaseEntityForUpdate(purchaseId);

        if (purchase.getStatus() != PurchaseStatus.DRAFT) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only draft purchases can be cancelled"
            );
        }

        purchase.setStatus(PurchaseStatus.CANCELLED);

        return PurchaseResponse.from(
                purchaseRepository.save(purchase)
        );
    }

    // GET PURCHASE WITH BUSINESS ISOLATION

    private Purchase getPurchaseEntity(Long purchaseId) {

        validatePurchaseId(purchaseId);

        Long businessId = getCurrentBusinessId();

        return purchaseRepository
                .findByIdAndBusiness_Id(purchaseId, businessId)
                .orElseThrow(() -> notFound("Purchase not found"));
    }

    // GET PURCHASE WITH ROW LOCK

    private Purchase getPurchaseEntityForUpdate(Long purchaseId) {

        validatePurchaseId(purchaseId);

        Long businessId = getCurrentBusinessId();

        return purchaseRepository
                .findByIdAndBusinessIdForUpdate(
                        purchaseId,
                        businessId
                )
                .orElseThrow(() -> notFound("Purchase not found"));
    }

    // VALIDATE PURCHASE ID

    private void validatePurchaseId(Long purchaseId) {

        if (purchaseId == null || purchaseId <= 0) {
            throw badRequest("Invalid purchase ID");
        }
    }

    // VALIDATE PURCHASE ITEM REQUEST

    private void validateItemRequest(PurchaseItemRequest request) {

        if (request == null
                || request.getProductId() == null
                || request.getProductId() <= 0
                || request.getQuantity() == null
                || request.getUnitCost() == null
                || request.getQuantity().compareTo(BigDecimal.ZERO) <= 0
                || request.getUnitCost().compareTo(BigDecimal.ZERO) <= 0) {

            throw badRequest(
                    "Valid product, quantity and unit cost are required"
            );
        }

        BigDecimal taxPercentage = request.getTaxPercentage();
        BigDecimal discountAmount = request.getDiscountAmount();

        if (taxPercentage == null || discountAmount == null) {
            throw badRequest(
                    "Tax percentage and discount amount are required"
            );
        }

        if (taxPercentage.compareTo(BigDecimal.ZERO) < 0
                || taxPercentage.compareTo(new BigDecimal("100")) > 0
                || discountAmount.compareTo(BigDecimal.ZERO) < 0) {

            throw badRequest(
                    "Invalid tax percentage or discount amount"
            );
        }

        if (request.getQuantity().stripTrailingZeros().scale() > 3) {
            throw badRequest(
                    "Quantity cannot have more than 3 decimal places"
            );
        }

        if (request.getUnitCost().stripTrailingZeros().scale() > 2) {
            throw badRequest(
                    "Unit cost cannot have more than 2 decimal places"
            );
        }

        if (taxPercentage.stripTrailingZeros().scale() > 2) {
            throw badRequest(
                    "Tax percentage cannot have more than 2 decimal places"
            );
        }
    }

    // GENERATE PURCHASE NUMBER

    private String generatePurchaseNumber() {

        return "PUR-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);
    }

    // CLEAN OPTIONAL STRINGS

    private String clean(String value) {

        return value == null || value.isBlank()
                ? null
                : value.trim();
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

    // COMMON RESPONSE EXCEPTIONS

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
}
