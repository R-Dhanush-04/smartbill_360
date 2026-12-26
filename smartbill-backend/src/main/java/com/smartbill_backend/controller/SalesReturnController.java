package com.smartbill_backend.controller;

import com.smartbill_backend.dto.SalesReturnRequest;
import com.smartbill_backend.dto.SalesReturnResponse;
import com.smartbill_backend.service.SalesReturnService;

import jakarta.validation.Valid;
import com.smartbill_backend.dto.CashfreeRefundResponse;
import com.smartbill_backend.service.SalesRefundService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sales-returns")
public class SalesReturnController {

    private final SalesReturnService salesReturnService;
    private final SalesRefundService salesRefundService;
    public SalesReturnController(
            SalesReturnService salesReturnService, SalesRefundService salesRefundService
    ) {
        this.salesReturnService = salesReturnService;
        this.salesRefundService = salesRefundService;
    }

    @PostMapping
    public ResponseEntity<SalesReturnResponse> createReturn(
            @Valid @RequestBody SalesReturnRequest request
    ) {

        SalesReturnResponse response =
                salesReturnService.createReturn(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<SalesReturnResponse>> getAllReturns() {

        return ResponseEntity.ok(
                salesReturnService.getAllReturns()
        );
    }

    @GetMapping("/invoice/{invoiceId}")
    public ResponseEntity<List<SalesReturnResponse>> getReturnsByInvoice(
            @PathVariable Long invoiceId
    ) {

        return ResponseEntity.ok(
                salesReturnService.getReturnsByInvoice(invoiceId)
        );
    }

    @GetMapping("/{returnId}")
    public ResponseEntity<SalesReturnResponse> getReturnById(
            @PathVariable Long returnId
    ) {

        return ResponseEntity.ok(
                salesReturnService.getReturnById(returnId)
        );
    }
    @PostMapping("/{returnId}/refund")
    public ResponseEntity<CashfreeRefundResponse> initiateRefund(
            @PathVariable Long returnId
    ) {
        return ResponseEntity.ok(
                salesRefundService.initiateRefund(returnId)
        );
    }

    @PostMapping("/{returnId}/refund/verify")
    public ResponseEntity<CashfreeRefundResponse> verifyRefund(
            @PathVariable Long returnId
    ) {
        return ResponseEntity.ok(
                salesRefundService.verifyRefund(returnId)
        );
    }
}