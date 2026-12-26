
package com.smartbill_backend.service;

import com.smartbill_backend.dto.SalesReturnItemRequest;
import com.smartbill_backend.dto.SalesReturnRequest;
import com.smartbill_backend.dto.SalesReturnResponse;

import com.smartbill_backend.entity.*;
import com.smartbill_backend.exception.BusinessRuleException;
import com.smartbill_backend.exception.ResourceNotFoundException;
import com.smartbill_backend.repository.*;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class SalesReturnService {

    private final SalesReturnRepository salesReturnRepository;
    private final SalesReturnItemRepository salesReturnItemRepository;
    private final InvoiceRepository invoiceRepository;
    private final BranchInventoryRepository branchInventoryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final CurrentBusiness currentBusiness;
    private final AuditLogService auditLogService;
    private final CustomerLedgerService customerLedgerService;
    public SalesReturnService(
            SalesReturnRepository salesReturnRepository,
            SalesReturnItemRepository salesReturnItemRepository,
            InvoiceRepository invoiceRepository,
            BranchInventoryRepository branchInventoryRepository,
            StockMovementRepository stockMovementRepository,
            CurrentBusiness currentBusiness,
            AuditLogService auditLogService, CustomerLedgerService customerLedgerService
    ) {
        this.salesReturnRepository = salesReturnRepository;
        this.salesReturnItemRepository = salesReturnItemRepository;
        this.invoiceRepository = invoiceRepository;
        this.branchInventoryRepository = branchInventoryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.currentBusiness = currentBusiness;
        this.auditLogService = auditLogService;
        this.customerLedgerService = customerLedgerService;
    }

    @Transactional
    public SalesReturnResponse createReturn(SalesReturnRequest request) {

        Long businessId = currentBusiness.getBusinessId();

        Invoice invoice = invoiceRepository
                .findByIdAndBusinessIdForUpdate(
                        request.invoiceId(),
                        businessId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Invoice not found")
                );

        if (invoice.getBranch() == null) {
            throw new BusinessRuleException(
                    "Sales return requires an invoice with a branch"
            );
        }

        if (request.items() == null || request.items().isEmpty()) {
            throw new BusinessRuleException(
                    "At least one return item is required"
            );
        }

        // Prevent duplicate invoice item IDs in one request.
        Set<Long> requestedItemIds = new HashSet<>();

        for (SalesReturnItemRequest itemRequest : request.items()) {

            if (!requestedItemIds.add(itemRequest.invoiceItemId())) {
                throw new BusinessRuleException(
                        "Duplicate invoice item in return request"
                );
            }
        }

        SalesReturn salesReturn = new SalesReturn();

        salesReturn.setReturnNumber(
                "RET-" + UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 16)
                        .toUpperCase()
        );

        salesReturn.setBusiness(invoice.getBusiness());
        salesReturn.setInvoice(invoice);
        salesReturn.setBranch(invoice.getBranch());
        salesReturn.setReason(request.reason());
        salesReturn.setStatus(SalesReturnStatus.COMPLETED);

        BigDecimal totalRefund = BigDecimal.ZERO;

        for (SalesReturnItemRequest itemRequest : request.items()) {

            InvoiceItem invoiceItem = invoice.getItems()
                    .stream()
                    .filter(item ->
                            item.getId().equals(itemRequest.invoiceItemId())
                    )
                    .findFirst()
                    .orElseThrow(() ->
                            new BusinessRuleException(
                                    "Invoice item does not belong to this invoice"
                            )
                    );

            int soldQuantity = invoiceItem.getQuantity();
            int returnQuantity = itemRequest.quantity();

            if (soldQuantity <= 0 || returnQuantity <= 0) {
                throw new BusinessRuleException(
                        "Invalid return quantity"
                );
            }

            Long alreadyReturned =
                    salesReturnItemRepository.getTotalReturnedQuantity(
                            invoiceItem.getId()
                    );

            if (alreadyReturned == null) {
                alreadyReturned = 0L;
            }

            int remainingQuantity =
                    soldQuantity - alreadyReturned.intValue();

            if (remainingQuantity <= 0 ||
                    returnQuantity > remainingQuantity) {

                throw new BusinessRuleException(
                        "Return quantity exceeds remaining sold quantity for "
                                + invoiceItem.getProductName()
                );
            }

            BigDecimal lineTotal = invoiceItem.getLineTotal();

            if (lineTotal == null || lineTotal.signum() < 0) {
                throw new BusinessRuleException(
                        "Invalid invoice item amount"
                );
            }

            // Get previously allocated refund for this invoice item.
            BigDecimal alreadyRefunded =
                    salesReturnItemRepository.getTotalRefundAmountByInvoiceItem(
                            invoiceItem.getId()
                    );

            if (alreadyRefunded == null) {
                alreadyRefunded = BigDecimal.ZERO;
            }

            BigDecimal remainingRefund =
                    lineTotal.subtract(alreadyRefunded);

            if (remainingRefund.signum() < 0) {
                throw new BusinessRuleException(
                        "Previously allocated refund exceeds invoice item amount"
                );
            }

            BigDecimal itemRefund;

            // Last return receives the exact remaining amount.
            if (returnQuantity == remainingQuantity) {

                itemRefund = remainingRefund;

            } else {

                itemRefund = lineTotal
                        .multiply(BigDecimal.valueOf(returnQuantity))
                        .divide(
                                BigDecimal.valueOf(soldQuantity),
                                2,
                                RoundingMode.HALF_UP
                        );
            }

            SalesReturnItem returnItem = new SalesReturnItem();

            returnItem.setInvoiceItem(invoiceItem);
            returnItem.setProduct(invoiceItem.getProduct());
            returnItem.setQuantity(returnQuantity);
            returnItem.setRefundAmount(itemRefund);

            salesReturn.addItem(returnItem);

            totalRefund = totalRefund.add(itemRefund);

            // Restore stock to the original invoice branch.
            restoreInventory(
                    invoice,
                    invoiceItem,
                    returnQuantity
            );
        }

        BigDecimal previousRefund =
                salesReturnItemRepository.getTotalRefundAmountByInvoice(
                        invoice.getId()
                );

        if (previousRefund == null) {
            previousRefund = BigDecimal.ZERO;
        }

        BigDecimal paidAmount = invoice.getPaidAmount() == null
                ? BigDecimal.ZERO
                : invoice.getPaidAmount();

        BigDecimal availablePaidAmount =
                paidAmount.subtract(previousRefund);

        if (availablePaidAmount.signum() < 0) {
            availablePaidAmount = BigDecimal.ZERO;
        }

        if (totalRefund.compareTo(availablePaidAmount) > 0) {
            throw new BusinessRuleException(
                    "Return refund amount exceeds the available paid amount"
            );
        }

        salesReturn.setRefundAmount(totalRefund);

        if (totalRefund.compareTo(BigDecimal.ZERO) == 0) {

            salesReturn.setRefundStatus(
                    SalesRefundStatus.NOT_REQUIRED
            );

        } else {

            salesReturn.setRefundStatus(
                    SalesRefundStatus.PENDING
            );
        }

        SalesReturn savedReturn = salesReturnRepository.saveAndFlush(salesReturn);
        customerLedgerService.recordSalesReturn(savedReturn);
        auditLogService.log(
                "CREATE",
                "SALES_RETURN",
                savedReturn.getId(),
                "Sales return created for invoice "
                        + invoice.getInvoiceNumber()
        );

        return SalesReturnResponse.from(savedReturn);
    }

    private void restoreInventory(
            Invoice invoice,
            InvoiceItem invoiceItem,
            int returnQuantity
    ) {

        Long businessId = invoice.getBusiness().getId();
        Long branchId = invoice.getBranch().getId();
        Long productId = invoiceItem.getProduct().getId();

        BranchInventory inventory =
                branchInventoryRepository.findForUpdate(
                        businessId,
                        branchId,
                        productId
                ).orElseGet(() -> {

                    BranchInventory newInventory =
                            new BranchInventory();

                    newInventory.setBusiness(invoice.getBusiness());
                    newInventory.setBranch(invoice.getBranch());
                    newInventory.setProduct(invoiceItem.getProduct());
                    newInventory.setQuantity(0);

                    return newInventory;
                });

        int previousStock = inventory.getQuantity();
        int newStock = previousStock + returnQuantity;

        inventory.setQuantity(newStock);

        branchInventoryRepository.save(inventory);

        StockMovement movement = new StockMovement();

        movement.setProduct(invoiceItem.getProduct());
        movement.setBranch(invoice.getBranch());
        movement.setMovementType(StockMovementType.RETURN_IN);
        movement.setQuantity(returnQuantity);
        movement.setPreviousStock(previousStock);
        movement.setNewStock(newStock);
        movement.setNote(
                "Sales return: " + invoice.getInvoiceNumber()
        );

        stockMovementRepository.save(movement);
    }

    @Transactional(readOnly = true)
    public List<SalesReturnResponse> getAllReturns() {

        Long businessId = currentBusiness.getBusinessId();

        return salesReturnRepository
                .findByBusiness_IdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(SalesReturnResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SalesReturnResponse> getReturnsByInvoice(
            Long invoiceId
    ) {

        Long businessId = currentBusiness.getBusinessId();

        invoiceRepository.findByIdAndBusinessId(invoiceId, businessId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Invoice not found")
                );

        return salesReturnRepository
                .findByBusiness_IdAndInvoice_IdOrderByCreatedAtDesc(
                        businessId,
                        invoiceId
                )
                .stream()
                .map(SalesReturnResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SalesReturnResponse getReturnById(Long returnId) {

        Long businessId = currentBusiness.getBusinessId();

        SalesReturn salesReturn = salesReturnRepository
                .findByIdAndBusiness_Id(returnId, businessId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Sales return not found"
                        )
                );

        return SalesReturnResponse.from(salesReturn);
    }
}
