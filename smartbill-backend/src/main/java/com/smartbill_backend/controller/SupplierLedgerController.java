
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.SupplierLedgerResponse;
import com.smartbill_backend.security.CurrentBusiness;
import com.smartbill_backend.service.SupplierLedgerService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierLedgerController {

    private final SupplierLedgerService supplierLedgerService;
    private final CurrentBusiness currentBusiness;

    public SupplierLedgerController(
            SupplierLedgerService supplierLedgerService,
            CurrentBusiness currentBusiness
    ) {
        this.supplierLedgerService = supplierLedgerService;
        this.currentBusiness = currentBusiness;
    }

    // Get supplier transaction history
    @GetMapping("/{supplierId}/ledger")
    public ResponseEntity<List<SupplierLedgerResponse>> getSupplierLedger(
            @PathVariable Long supplierId
    ) {
        return ResponseEntity.ok(
                supplierLedgerService.getSupplierLedger(
                        currentBusiness.getBusinessId(),
                        supplierId
                )
        );
    }

    // Get supplier outstanding balance
    @GetMapping("/{supplierId}/outstanding")
    public ResponseEntity<BigDecimal> getOutstandingBalance(
            @PathVariable Long supplierId
    ) {
        return ResponseEntity.ok(
                supplierLedgerService.getOutstandingBalance(
                        currentBusiness.getBusinessId(),
                        supplierId
                )
        );
    }
}
