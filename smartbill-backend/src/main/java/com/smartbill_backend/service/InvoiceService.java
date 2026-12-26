
package com.smartbill_backend.service;

import com.smartbill_backend.dto.InvoiceRequest;
import com.smartbill_backend.dto.InvoiceResponse;

import com.smartbill_backend.entity.*;

import com.smartbill_backend.exception.ResourceNotFoundException;

import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.InvoiceRepository;
import com.smartbill_backend.repository.StockMovementRepository;
import com.smartbill_backend.repository.StockReservationRepository;
import com.smartbill_backend.repository.UserRepository;

import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class InvoiceService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int MONEY_SCALE = 2;

    private final NotificationService notificationService;
    private final CustomerLedgerService customerLedgerService;
    private final InvoiceRepository invoiceRepository;
    private final CustomerService customerService;
    private final ProductService productService;
    private final StockMovementRepository stockMovementRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final BranchInventoryRepository branchInventoryRepository;
    private final StockReservationRepository stockReservationRepository;
    private final CurrentBusiness currentBusiness;
    private final StockValuationService stockValuationService;

    public InvoiceService(
            NotificationService notificationService,
            CustomerLedgerService customerLedgerService,
            InvoiceRepository invoiceRepository,
            CustomerService customerService,
            ProductService productService,
            StockMovementRepository stockMovementRepository,
            BusinessRepository businessRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            BranchInventoryRepository branchInventoryRepository,
            StockReservationRepository stockReservationRepository,
            CurrentBusiness currentBusiness,
            StockValuationService stockValuationService) {

        this.notificationService = notificationService;
        this.customerLedgerService = customerLedgerService;
        this.invoiceRepository = invoiceRepository;
        this.customerService = customerService;
        this.productService = productService;
        this.stockMovementRepository = stockMovementRepository;
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.branchInventoryRepository = branchInventoryRepository;
        this.stockReservationRepository = stockReservationRepository;
        this.currentBusiness = currentBusiness;
        this.stockValuationService = stockValuationService;
    }

    // CREATE INVOICE
    @Transactional
    public InvoiceResponse createInvoice(InvoiceRequest request) {

        if (request == null
                || request.getItems() == null
                || request.getItems().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invoice must contain at least one item"
            );
        }

        Long businessId = currentBusiness.getBusinessId();
        Long userId = currentBusiness.getUserId();

        Business business = businessRepository
                .findByIdAndActiveTrue(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Business not found or inactive"
                ));

        User createdBy = userRepository
                .findByIdAndActiveTrue(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User account is inactive or not found"
                ));

        Branch branch = branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        request.getBranchId(),
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found or inactive"
                ));

        String branchStateCode = normalizeStateCode(
                branch.getStateCode(),
                "Branch state code is missing or invalid"
        );

        String placeOfSupplyStateCode = normalizeStateCode(
                request.getPlaceOfSupplyStateCode(),
                "Place of supply state code is missing or invalid"
        );

        boolean intraState = branchStateCode.equals(
                placeOfSupplyStateCode
        );

        // Customer is optional.
        Customer customer = request.getCustomerId() == null
                ? null
                : customerService.getCustomerById(request.getCustomerId());

        // Merge duplicate products.
        Map<Long, AggregatedInvoiceItem> productItems = new TreeMap<>();

        // Prevent the same reservation from being used twice.
        Set<Long> usedReservationIds = new HashSet<>();

        try {

            for (InvoiceRequest.InvoiceItemRequest itemRequest
                    : request.getItems()) {

                if (itemRequest == null
                        || itemRequest.getProductId() == null
                        || itemRequest.getQuantity() == null
                        || itemRequest.getProductId() <= 0
                        || itemRequest.getQuantity() <= 0) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid invoice item"
                    );
                }

                BigDecimal discount = itemRequest.getDiscountAmount();

                if (discount == null
                        || discount.compareTo(ZERO) < 0
                        || discount.stripTrailingZeros().scale() > MONEY_SCALE) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid item discount amount"
                    );
                }

                discount = discount.setScale(
                        MONEY_SCALE,
                        RoundingMode.HALF_UP
                );

                AggregatedInvoiceItem aggregatedItem =
                        productItems.computeIfAbsent(
                                itemRequest.getProductId(),
                                id -> new AggregatedInvoiceItem()
                        );

                aggregatedItem.quantity = Math.addExact(
                        aggregatedItem.quantity,
                        itemRequest.getQuantity()
                );

                aggregatedItem.discountAmount =
                        aggregatedItem.discountAmount.add(discount);

                Long reservationId = itemRequest.getReservationId();

                if (reservationId != null) {

                    if (reservationId <= 0) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Invalid reservation ID"
                        );
                    }

                    if (!usedReservationIds.add(reservationId)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "The same reservation cannot be used twice"
                        );
                    }

                    aggregatedItem.reservationIds.add(reservationId);
                }
            }

        } catch (ArithmeticException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invoice quantity or discount is too large"
            );
        }

        Invoice invoice = new Invoice();

        invoice.setInvoiceNumber(
                "INV-" + UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .toUpperCase(Locale.ROOT)
        );

        invoice.setBusiness(business);
        invoice.setBranch(branch);
        invoice.setCustomer(customer);
        invoice.setCreatedBy(createdBy);

        invoice.setBranchStateCode(branchStateCode);
        invoice.setPlaceOfSupplyStateCode(placeOfSupplyStateCode);

        BigDecimal subtotal = ZERO;
        BigDecimal totalDiscount = ZERO;
        BigDecimal taxableAmount = ZERO;

        BigDecimal totalCgst = ZERO;
        BigDecimal totalSgst = ZERO;
        BigDecimal totalIgst = ZERO;
        BigDecimal totalGst = ZERO;

        // Process products in ascending ID order.
        for (Map.Entry<Long, AggregatedInvoiceItem> entry
                : productItems.entrySet()) {

            Long productId = entry.getKey();
            AggregatedInvoiceItem aggregatedItem = entry.getValue();

            Integer requestedQuantity = aggregatedItem.quantity;
            BigDecimal discountAmount = aggregatedItem.discountAmount;

            Product product =
                    productService.getProductEntityForUpdate(productId);

            BigDecimal unitPrice = product.getPrice();

            if (unitPrice == null
                    || unitPrice.compareTo(ZERO) <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid price for product: " + product.getName()
                );
            }

            BigDecimal gstRate = product.getGstRate();

            if (gstRate == null
                    || gstRate.compareTo(ZERO) < 0
                    || gstRate.compareTo(HUNDRED) > 0
                    || gstRate.stripTrailingZeros().scale() > MONEY_SCALE) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid GST rate for product: " + product.getName()
                );
            }

            // RESERVATION VALIDATION
            List<StockReservation> lockedReservations = new ArrayList<>();
            int reservedQuantity = 0;

            if (!aggregatedItem.reservationIds.isEmpty()) {

                List<Long> sortedReservationIds =
                        aggregatedItem.reservationIds.stream()
                                .sorted()
                                .toList();

                LocalDateTime now = LocalDateTime.now();

                for (Long reservationId : sortedReservationIds) {

                    StockReservation reservation =
                            stockReservationRepository.findForUpdate(
                                    reservationId,
                                    businessId
                            ).orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "Reservation not found: " + reservationId
                            ));

                    if (reservation.getStatus()
                            != StockReservationStatus.ACTIVE) {

                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Reservation is not active: " + reservationId
                        );
                    }

                    if (reservation.getExpiresAt() == null
                            || !reservation.getExpiresAt().isAfter(now)) {

                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Reservation has expired: " + reservationId
                        );
                    }

                    if (!Objects.equals(
                            reservation.getBusiness().getId(),
                            businessId)
                            || !Objects.equals(
                            reservation.getBranch().getId(),
                            branch.getId())
                            || !Objects.equals(
                            reservation.getProduct().getId(),
                            productId)) {

                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Reservation does not match this invoice item"
                        );
                    }

                    Integer reservationQuantity = reservation.getQuantity();

                    if (reservationQuantity == null
                            || reservationQuantity <= 0) {

                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Invalid reservation quantity"
                        );
                    }

                    reservedQuantity = Math.addExact(
                            reservedQuantity,
                            reservationQuantity
                    );

                    lockedReservations.add(reservation);
                }

                if (reservedQuantity != requestedQuantity) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Reservation quantity must exactly match invoice quantity for product: "
                                    + product.getName()
                    );
                }
            }

            // Lock stock for this branch and product.
            BranchInventory branchInventory =
                    branchInventoryRepository.findForUpdate(
                            businessId,
                            branch.getId(),
                            productId
                    ).orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Branch stock is not initialized for product: "
                                    + product.getName()
                    ));

            Integer availableStock = branchInventory.getQuantity();

            if (availableStock == null || availableStock < 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid branch stock for product: "
                                + product.getName()
                );
            }

            // NORMAL BILLING: reserved stock cannot be sold.
            // RESERVED BILLING: supplied reservations cover the quantity.
            if (aggregatedItem.reservationIds.isEmpty()) {

                Long activeReservedQuantity =
                        stockReservationRepository.getActiveReservedQuantity(
                                businessId,
                                branch.getId(),
                                productId,
                                StockReservationStatus.ACTIVE,
                                LocalDateTime.now()
                        );

                int reservedStock = activeReservedQuantity == null
                        ? 0
                        : Math.toIntExact(activeReservedQuantity);

                int sellableStock = availableStock - reservedStock;

                if (sellableStock < requestedQuantity) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Insufficient unreserved stock in branch "
                                    + branch.getName()
                                    + " for product: "
                                    + product.getName()
                    );
                }

            } else if (availableStock < requestedQuantity) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient physical stock for reserved product: "
                                + product.getName()
                );
            }

            // Confirm reservations inside this invoice transaction.
            if (!lockedReservations.isEmpty()) {

                LocalDateTime completedAt = LocalDateTime.now();

                for (StockReservation reservation : lockedReservations) {

                    reservation.setStatus(StockReservationStatus.CONFIRMED);
                    reservation.setCompletedAt(completedAt);

                    stockReservationRepository.save(reservation);
                }
            }

            unitPrice = unitPrice.setScale(
                    MONEY_SCALE,
                    RoundingMode.HALF_UP
            );

            gstRate = gstRate.setScale(
                    MONEY_SCALE,
                    RoundingMode.HALF_UP
            );

            // STOCK VALUATION: capture weighted average cost at sale.
            BigDecimal costAtSale = stockValuationService.issueStock(
                    businessId,
                    branch.getId(),
                    productId,
                    requestedQuantity
            );

            // Gross amount = unit price x quantity.
            BigDecimal grossAmount = unitPrice
                    .multiply(BigDecimal.valueOf(requestedQuantity))
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);

            if (discountAmount.compareTo(grossAmount) > 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Discount cannot exceed gross amount for product: "
                                + product.getName()
                );
            }

            // Taxable amount = gross amount - discount.
            BigDecimal itemTaxableAmount = grossAmount
                    .subtract(discountAmount)
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);

            // GST = taxable amount x GST rate / 100.
            BigDecimal gstAmount = itemTaxableAmount
                    .multiply(gstRate)
                    .divide(
                            HUNDRED,
                            MONEY_SCALE,
                            RoundingMode.HALF_UP
                    );

            BigDecimal itemCgst = ZERO;
            BigDecimal itemSgst = ZERO;
            BigDecimal itemIgst = ZERO;

            if (intraState) {

                itemCgst = gstAmount.divide(
                        BigDecimal.valueOf(2),
                        MONEY_SCALE,
                        RoundingMode.HALF_UP
                );

                itemSgst = gstAmount.subtract(itemCgst);

            } else {

                itemIgst = gstAmount;
            }

            // Final line amount including GST.
            BigDecimal lineTotal = itemTaxableAmount
                    .add(gstAmount)
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);

            // Create invoice item with product and cost snapshots.
            InvoiceItem item = new InvoiceItem();

            item.setProduct(product);
            item.setProductName(product.getName());
            item.setProductSku(product.getSku());
            item.setHsnCode(product.getHsnCode());

            item.setUnitPrice(unitPrice);
            item.setQuantity(requestedQuantity);

            item.setCostPriceAtSale(
                    costAtSale.setScale(4, RoundingMode.HALF_UP)
            );

            item.setGrossAmount(grossAmount);
            item.setDiscountAmount(discountAmount);
            item.setTaxableAmount(itemTaxableAmount);

            item.setGstRate(gstRate);
            item.setGstAmount(gstAmount);
            item.setCgstAmount(itemCgst);
            item.setSgstAmount(itemSgst);
            item.setIgstAmount(itemIgst);

            item.setLineTotal(lineTotal);

            invoice.addItem(item);

            // Accumulate invoice totals.
            subtotal = subtotal.add(grossAmount);
            totalDiscount = totalDiscount.add(discountAmount);
            taxableAmount = taxableAmount.add(itemTaxableAmount);

            totalCgst = totalCgst.add(itemCgst);
            totalSgst = totalSgst.add(itemSgst);
            totalIgst = totalIgst.add(itemIgst);
            totalGst = totalGst.add(gstAmount);

            // Deduct branch inventory exactly once.
            int previousStock = availableStock;
            int newStock = previousStock - requestedQuantity;

            branchInventory.setQuantity(newStock);

            branchInventoryRepository.save(branchInventory);

            // AUTOMATIC LOW STOCK NOTIFICATION.
            // Notify only when stock crosses the minimum threshold.
            Integer minimumStock = branchInventory.getMinimumStock();

            if (minimumStock != null
                    && previousStock > minimumStock
                    && newStock <= minimumStock) {

                notificationService.createNotification(
                        businessId,
                        userId,
                        NotificationType.LOW_STOCK,
                        "Low Stock Alert",
                        product.getName()
                                + " stock is low at branch "
                                + branch.getName()
                                + ". Available quantity: "
                                + newStock
                );
            }

            // Record one stock movement for this aggregated product.
            StockMovement movement = new StockMovement();

            movement.setProduct(product);
            movement.setBranch(branch);
            movement.setMovementType(StockMovementType.OUT);
            movement.setQuantity(requestedQuantity);
            movement.setPreviousStock(previousStock);
            movement.setNewStock(newStock);

            movement.setNote(
                    "Invoice " + invoice.getInvoiceNumber()
                            + " | Branch: " + branch.getBranchCode()
            );

            stockMovementRepository.save(movement);
        }

        // Final invoice totals.
        subtotal = money(subtotal);
        totalDiscount = money(totalDiscount);
        taxableAmount = money(taxableAmount);

        totalCgst = money(totalCgst);
        totalSgst = money(totalSgst);
        totalIgst = money(totalIgst);
        totalGst = money(totalGst);

        BigDecimal totalAmount = money(
                taxableAmount.add(totalGst)
        );

        invoice.setSubtotal(subtotal);
        invoice.setDiscountAmount(totalDiscount);
        invoice.setTaxableAmount(taxableAmount);

        invoice.setCgstAmount(totalCgst);
        invoice.setSgstAmount(totalSgst);
        invoice.setIgstAmount(totalIgst);
        invoice.setTotalGstAmount(totalGst);

        invoice.setTotalAmount(totalAmount);

        // Initial payment state remains UNPAID.
        invoice.setPaidAmount(ZERO);

        // Invoice, stock, valuation and reservations share one transaction.
        Invoice savedInvoice = invoiceRepository.save(invoice);

        // AUTOMATIC INVOICE CREATED NOTIFICATION.
        notificationService.createNotification(
                businessId,
                userId,
                NotificationType.INVOICE_CREATED,
                "Invoice Created",
                "Invoice " + savedInvoice.getInvoiceNumber()
                        + " has been created successfully."
        );

        return new InvoiceResponse(savedInvoice);
    }

    // GET ALL BUSINESS INVOICES
    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices() {

        Long businessId = currentBusiness.getBusinessId();

        return invoiceRepository
                .findByBusinessIdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(InvoiceResponse::new)
                .toList();
    }

    // GET LOGGED-IN USER'S INVOICES
    @Transactional(readOnly = true)
    public List<InvoiceResponse> getMyInvoices() {

        Long businessId = currentBusiness.getBusinessId();
        Long userId = currentBusiness.getUserId();

        return invoiceRepository
                .findByBusinessIdAndCreatedByIdOrderByCreatedAtDesc(
                        businessId,
                        userId
                )
                .stream()
                .map(InvoiceResponse::new)
                .toList();
    }

    // GET INVOICE BY ID
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {

        if (id == null || id <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid invoice ID"
            );
        }

        Long businessId = currentBusiness.getBusinessId();

        Invoice invoice = invoiceRepository
                .findByIdAndBusinessId(id, businessId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Invoice not found with id: " + id
                ));

        boolean isCashier = BusinessRole.CASHIER.name()
                .equals(currentBusiness.getRole());

        if (isCashier && !Objects.equals(
                invoice.getCreatedBy().getId(),
                currentBusiness.getUserId()
        )) {

            throw new ResourceNotFoundException(
                    "Invoice not found with id: " + id
            );
        }

        return new InvoiceResponse(invoice);
    }

    // MONEY ROUNDING
    private BigDecimal money(BigDecimal amount) {

        return amount.setScale(
                MONEY_SCALE,
                RoundingMode.HALF_UP
        );
    }

    // STATE CODE VALIDATION
    private String normalizeStateCode(
            String stateCode,
            String errorMessage) {

        if (stateCode == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    errorMessage
            );
        }

        String normalized = stateCode.trim();

        if (!normalized.matches("[0-9]{2}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    errorMessage
            );
        }

        return normalized;
    }

    // HELPER CLASS FOR DUPLICATE PRODUCTS
    private static class AggregatedInvoiceItem {

        private int quantity = 0;

        private BigDecimal discountAmount = BigDecimal.ZERO;

        private List<Long> reservationIds = new ArrayList<>();
    }
}
