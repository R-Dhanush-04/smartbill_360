
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.PurchasePaymentRequest;
import com.smartbill_backend.dto.PurchasePaymentResponse;
import com.smartbill_backend.dto.PurchaseRequest;
import com.smartbill_backend.dto.PurchaseResponse;
import com.smartbill_backend.dto.PurchaseReturnRequest;
import com.smartbill_backend.dto.PurchaseReturnResponse;
import com.smartbill_backend.dto.SupplierOutstandingResponse;

import com.smartbill_backend.entity.PurchaseStatus;

import com.smartbill_backend.service.PurchasePaymentService;
import com.smartbill_backend.service.PurchaseReturnService;
import com.smartbill_backend.service.PurchaseService;
import com.smartbill_backend.service.SupplierOutstandingService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/purchases")
public class PurchaseController {

    private final PurchaseService purchaseService;
    private final PurchasePaymentService purchasePaymentService;
    private final SupplierOutstandingService supplierOutstandingService;
    private final PurchaseReturnService purchaseReturnService;

    public PurchaseController(
            PurchaseService purchaseService,
            PurchasePaymentService purchasePaymentService,
            SupplierOutstandingService supplierOutstandingService,
            PurchaseReturnService purchaseReturnService
    ) {
        this.purchaseService = purchaseService;
        this.purchasePaymentService = purchasePaymentService;
        this.supplierOutstandingService = supplierOutstandingService;
        this.purchaseReturnService = purchaseReturnService;
    }

    // CREATE PURCHASE
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResponse createPurchase(
            @Valid @RequestBody PurchaseRequest request
    ) {
        return purchaseService.createPurchase(request);
    }

    // GET ALL PURCHASES
    @GetMapping
    public List<PurchaseResponse> getAllPurchases() {
        return purchaseService.getAllPurchases();
    }

    // GET PURCHASE BY ID
    @GetMapping("/{id}")
    public PurchaseResponse getPurchaseById(
            @PathVariable Long id
    ) {
        return purchaseService.getPurchaseById(id);
    }

    // RECEIVE PURCHASE
    @PostMapping("/{id}/receive")
    public PurchaseResponse receivePurchase(
            @PathVariable Long id
    ) {
        return purchaseService.receivePurchase(id);
    }

    // CANCEL PURCHASE
    @PostMapping("/{id}/cancel")
    public PurchaseResponse cancelPurchase(
            @PathVariable Long id
    ) {
        return purchaseService.cancelPurchase(id);
    }

    // FILTER AND PAGINATE PURCHASES
    @GetMapping("/filter")
    public Page<PurchaseResponse> filterPurchases(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) PurchaseStatus status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,
            @PageableDefault(
                    size = 20,
                    sort = "purchaseDate",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        return purchaseService.filterPurchases(
                search,
                supplierId,
                status,
                fromDate,
                toDate,
                pageable
        );
    }

    // ADD PURCHASE PAYMENT
    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchasePaymentResponse addPayment(
            @PathVariable Long id,
            @Valid @RequestBody PurchasePaymentRequest request
    ) {
        return purchasePaymentService.addPayment(id, request);
    }

    // GET PURCHASE PAYMENT HISTORY
    @GetMapping("/{id}/payments")
    public List<PurchasePaymentResponse> getPayments(
            @PathVariable Long id
    ) {
        return purchasePaymentService.getPayments(id);
    }

    // GET SUPPLIER OUTSTANDING
    @GetMapping("/supplier-outstanding")
    public List<SupplierOutstandingResponse> getSupplierOutstanding() {
        return supplierOutstandingService.getSupplierOutstanding();
    }

    // CREATE PURCHASE RETURN
    @PostMapping("/returns")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseReturnResponse createPurchaseReturn(
            @Valid @RequestBody PurchaseReturnRequest request
    ) {
        return purchaseReturnService.createReturn(request);
    }

    // GET ALL PURCHASE RETURNS
    @GetMapping("/returns")
    public List<PurchaseReturnResponse> getAllReturns() {
        return purchaseReturnService.getAllReturns();
    }

    // GET RETURNS BY PURCHASE
    @GetMapping("/{id}/returns")
    public List<PurchaseReturnResponse> getReturnsByPurchase(
            @PathVariable Long id
    ) {
        return purchaseReturnService.getReturnsByPurchase(id);
    }
}
