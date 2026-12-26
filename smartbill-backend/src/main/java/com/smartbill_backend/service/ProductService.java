
package com.smartbill_backend.service;

import com.smartbill_backend.dto.ProductRequest;
import com.smartbill_backend.dto.ProductResponse;
import com.smartbill_backend.dto.ProductUpdateRequest;

import com.smartbill_backend.entity.Branch;
import com.smartbill_backend.entity.BranchInventory;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.Product;
import com.smartbill_backend.entity.StockMovement;
import com.smartbill_backend.entity.StockMovementType;

import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.ProductRepository;
import com.smartbill_backend.repository.StockMovementRepository;

import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class ProductService {

    private static final int SKU_MAX_LENGTH = 50;
    private static final int PRODUCT_NAME_MAX_LENGTH = 150;
    private static final int HSN_MAX_LENGTH = 20;
    private static final int BARCODE_MAX_LENGTH = 100;

    private final SubscriptionUsageLimitService usageLimitService;
    private final ProductRepository productRepository;
    private final BusinessRepository businessRepository;
    private final StockMovementRepository stockMovementRepository;
    private final CurrentBusiness currentBusiness;
    private final BranchRepository branchRepository;
    private final BranchInventoryRepository branchInventoryRepository;
    private final AuditLogService auditLogService;

    public ProductService(
            SubscriptionUsageLimitService usageLimitService,
            ProductRepository productRepository,
            BusinessRepository businessRepository,
            StockMovementRepository stockMovementRepository,
            CurrentBusiness currentBusiness,
            BranchRepository branchRepository,
            BranchInventoryRepository branchInventoryRepository,
            AuditLogService auditLogService
    ) {
        this.usageLimitService = usageLimitService;
        this.productRepository = productRepository;
        this.businessRepository = businessRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.currentBusiness = currentBusiness;
        this.branchRepository = branchRepository;
        this.branchInventoryRepository = branchInventoryRepository;
        this.auditLogService = auditLogService;
    }

    // GET ALL ACTIVE PRODUCTS WITH TOTAL BRANCH STOCK
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {

        Long businessId = getCurrentBusinessId();

        return productRepository
                .findByBusinessIdAndActiveTrue(businessId)
                .stream()
                .map(product -> {

                    Long totalStock = getTotalBranchStock(
                            businessId,
                            product.getId()
                    );

                    return ProductResponse.from(product, totalStock);
                })
                .toList();
    }

    // GET PRODUCT BY ID WITH TOTAL BRANCH STOCK
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {

        validateId(id);

        Long businessId = getCurrentBusinessId();

        Product product = getProductEntity(id);

        Long totalStock = getTotalBranchStock(
                businessId,
                product.getId()
        );

        return ProductResponse.from(product, totalStock);
    }

    // CREATE PRODUCT + BRANCH OPENING STOCK
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {

        validateCreateRequest(request);
        validateGstRate(request.getGstRate());

        Long businessId = getCurrentBusinessId();

        Business business = businessRepository
                .findByIdAndActiveTrue(businessId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Business not found or inactive"
                        )
                );

        // Validate branch belongs to current business.
        Branch branch = branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        request.getBranchId(),
                        businessId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Branch not found or inactive"
                        )
                );

        // Validate subscription and product plan limit.
        usageLimitService.validateProductLimit(businessId);

        String name = normalizeName(request.getName());
        String sku = normalizeSku(request.getSku());
        String barcode = normalizeBarcode(request.getBarcode());
        String hsnCode = normalizeHsnCode(request.getHsnCode());

        validatePrice(request.getPrice());

        if (request.getQuantity() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product quantity cannot be negative"
            );
        }

        // Check duplicate SKU within business.
        if (productRepository.existsBySkuAndBusinessIdAndActiveTrue(
                sku,
                businessId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "SKU already exists in this business"
            );
        }

        // Check duplicate barcode within business.
        validateBarcodeNotExists(barcode, businessId);

        // Create product.
        Product product = new Product();

        product.setName(name);
        product.setSku(sku);
        product.setBarcode(barcode);
        product.setPrice(request.getPrice());
        product.setHsnCode(hsnCode);
        product.setGstRate(request.getGstRate());

        // BranchInventory is the source of truth for stock.
        product.setQuantity(0);

        product.setActive(true);
        product.setBusiness(business);

        Product saved = productRepository.save(product);

        // Create branch-wise inventory.
        BranchInventory inventory = new BranchInventory();

        inventory.setBusiness(business);
        inventory.setBranch(branch);
        inventory.setProduct(saved);
        inventory.setQuantity(request.getQuantity());

        branchInventoryRepository.save(inventory);

        // Record opening stock movement.
        if (request.getQuantity() > 0) {

            StockMovement movement = new StockMovement();

            movement.setProduct(saved);
            movement.setBranch(branch);
            movement.setMovementType(StockMovementType.IN);
            movement.setQuantity(request.getQuantity());
            movement.setPreviousStock(0);
            movement.setNewStock(request.getQuantity());
            movement.setNote(
                    "Opening stock - " + branch.getBranchCode()
            );

            stockMovementRepository.save(movement);
        }

        // AUDIT LOG: PRODUCT CREATED
        auditLogService.log(
                "CREATE",
                "PRODUCT",
                saved.getId(),
                "New product created"
        );

        return ProductResponse.from(
                saved,
                (long) request.getQuantity()
        );
    }

    // UPDATE PRODUCT
    // Stock changes must go through InventoryService.
    @Transactional
    public ProductResponse updateProduct(
            Long id,
            ProductUpdateRequest request
    ) {

        validateId(id);
        validateUpdateRequest(request);
        validateGstRate(request.getGstRate());

        Long businessId = getCurrentBusinessId();

        Product product = getProductEntity(id);

        String name = normalizeName(request.getName());
        String sku = normalizeSku(request.getSku());
        String barcode = normalizeBarcode(request.getBarcode());
        String hsnCode = normalizeHsnCode(request.getHsnCode());

        validatePrice(request.getPrice());

        if (productRepository.existsBySkuAndBusinessIdAndIdNotAndActiveTrue(
                sku,
                businessId,
                id
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "SKU already exists in this business"
            );
        }

        // Check duplicate barcode excluding current product.
        validateBarcodeNotExistsForUpdate(
                barcode,
                businessId,
                id
        );

        product.setName(name);
        product.setSku(sku);
        product.setBarcode(barcode);
        product.setPrice(request.getPrice());
        product.setHsnCode(hsnCode);
        product.setGstRate(request.getGstRate());

        Product saved = productRepository.save(product);

        Long totalStock = getTotalBranchStock(
                businessId,
                saved.getId()
        );

        // AUDIT LOG: PRODUCT UPDATED
        auditLogService.log(
                "UPDATE",
                "PRODUCT",
                saved.getId(),
                "Product details updated"
        );

        return ProductResponse.from(saved, totalStock);
    }

    // SOFT DELETE PRODUCT
    // Free SKU and barcode for future reuse.
    @Transactional
    public void deleteProduct(Long id) {

        validateId(id);

        Product product = getProductEntity(id);

        product.setActive(false);
        product.setSku(freedSku(product));

        // Release barcode because database unique constraint
        // applies to inactive products also.
        product.setBarcode(null);

        Product saved = productRepository.save(product);

        // AUDIT LOG: PRODUCT DELETED
        auditLogService.log(
                "DELETE",
                "PRODUCT",
                saved.getId(),
                "Product deactivated"
        );
    }

    // GET TOTAL STOCK ACROSS ALL BUSINESS BRANCHES
    private Long getTotalBranchStock(
            Long businessId,
            Long productId
    ) {

        Long totalStock = branchInventoryRepository
                .getTotalStockByBusinessAndProduct(
                        businessId,
                        productId
                );

        return totalStock != null ? totalStock : 0L;
    }

    // GET ACTIVE PRODUCT ENTITY
    // Used internally by other services.
    @Transactional(readOnly = true)
    public Product getProductEntity(Long id) {

        validateId(id);

        Long businessId = getCurrentBusinessId();

        return productRepository
                .findByIdAndBusinessIdAndActiveTrue(id, businessId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found"
                        )
                );
    }

    // GET PRODUCT ENTITY WITH ROW LOCK
    // Used by invoice and inventory operations.
    @Transactional
    public Product getProductEntityForUpdate(Long id) {

        validateId(id);

        Long businessId = getCurrentBusinessId();

        return productRepository
                .findByIdAndBusinessIdForUpdate(id, businessId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found"
                        )
                );
    }

    // CHECK BARCODE DUPLICATE DURING CREATE
    private void validateBarcodeNotExists(
            String barcode,
            Long businessId
    ) {

        if (barcode == null) {
            return;
        }

        if (productRepository.existsByBarcodeAndBusinessIdAndActiveTrue(
                barcode,
                businessId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Barcode already exists in this business"
            );
        }
    }

    // CHECK BARCODE DUPLICATE DURING UPDATE
    private void validateBarcodeNotExistsForUpdate(
            String barcode,
            Long businessId,
            Long productId
    ) {

        if (barcode == null) {
            return;
        }

        if (productRepository
                .existsByBarcodeAndBusinessIdAndIdNotAndActiveTrue(
                        barcode,
                        businessId,
                        productId
                )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Barcode already exists in this business"
            );
        }
    }

    // NORMALIZE BARCODE
    private String normalizeBarcode(String barcode) {

        if (barcode == null || barcode.isBlank()) {
            return null;
        }

        String value = barcode.trim();

        if (value.length() > BARCODE_MAX_LENGTH) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Barcode cannot exceed 100 characters"
            );
        }

        return value;
    }

    // GET CURRENT BUSINESS ID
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

    // VALIDATE PRODUCT ID
    private void validateId(Long id) {

        if (id == null || id <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid product ID"
            );
        }
    }

    // VALIDATE CREATE REQUEST
    private void validateCreateRequest(ProductRequest request) {

        if (request == null
                || request.getBranchId() == null
                || request.getBranchId() <= 0
                || request.getQuantity() == null
                || request.getName() == null
                || request.getName().isBlank()
                || request.getSku() == null
                || request.getSku().isBlank()
                || request.getPrice() == null
                || request.getGstRate() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product name, SKU, branch, quantity, price and GST rate are required"
            );
        }
    }

    // VALIDATE UPDATE REQUEST
    private void validateUpdateRequest(ProductUpdateRequest request) {

        if (request == null
                || request.getName() == null
                || request.getName().isBlank()
                || request.getSku() == null
                || request.getSku().isBlank()
                || request.getPrice() == null
                || request.getGstRate() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product name, SKU, price and GST rate are required"
            );
        }
    }

    // NORMALIZE PRODUCT NAME
    private String normalizeName(String name) {

        String value = name.trim();

        if (value.length() > PRODUCT_NAME_MAX_LENGTH) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product name cannot exceed 150 characters"
            );
        }

        return value;
    }

    // NORMALIZE SKU
    private String normalizeSku(String sku) {

        String value = sku.trim().toUpperCase(Locale.ROOT);

        if (value.isBlank() || value.length() > SKU_MAX_LENGTH) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "SKU must be between 1 and 50 characters"
            );
        }

        return value;
    }

    // NORMALIZE HSN CODE
    private String normalizeHsnCode(String hsnCode) {

        if (hsnCode == null || hsnCode.isBlank()) {
            return null;
        }

        String value = hsnCode.trim().toUpperCase(Locale.ROOT);

        if (value.length() > HSN_MAX_LENGTH) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "HSN code cannot exceed 20 characters"
            );
        }

        return value;
    }

    // VALIDATE GST RATE
    private void validateGstRate(BigDecimal gstRate) {

        if (gstRate == null
                || gstRate.compareTo(BigDecimal.ZERO) < 0
                || gstRate.compareTo(new BigDecimal("100")) > 0
                || gstRate.stripTrailingZeros().scale() > 2) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "GST rate must be between 0 and 100 with maximum 2 decimal places"
            );
        }
    }

    // VALIDATE PRICE
    private void validatePrice(BigDecimal price) {

        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product price must be greater than zero"
            );
        }

        if (price.stripTrailingZeros().scale() > 2) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product price cannot have more than 2 decimal places"
            );
        }
    }

    // GENERATE UNIQUE SKU FOR DELETED PRODUCT
    private String freedSku(Product product) {

        String value = "DEL"
                + product.getId()
                + "-"
                + product.getSku();

        return value.length() > SKU_MAX_LENGTH
                ? value.substring(0, SKU_MAX_LENGTH)
                : value;
    }
}
