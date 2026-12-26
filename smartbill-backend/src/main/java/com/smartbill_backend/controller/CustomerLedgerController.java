package com.smartbill_backend.controller;

import com.smartbill_backend.dto.CustomerLedgerResponse;
import com.smartbill_backend.security.CurrentBusiness;
import com.smartbill_backend.service.CustomerLedgerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerLedgerController {

    private final CustomerLedgerService customerLedgerService;
    private final CurrentBusiness currentBusiness;

    public CustomerLedgerController(
            CustomerLedgerService customerLedgerService,
            CurrentBusiness currentBusiness
    ) {

        this.customerLedgerService = customerLedgerService;
        this.currentBusiness = currentBusiness;
    }

    // Get customer transaction history
    @GetMapping("/{customerId}/ledger")
    public ResponseEntity<List<CustomerLedgerResponse>> getCustomerLedger(
            @PathVariable Long customerId
    ) {

        return ResponseEntity.ok(
                customerLedgerService.getCustomerLedger(
                        currentBusiness.getBusinessId(),
                        customerId
                )
        );
    }

    // Get customer outstanding balance
    @GetMapping("/{customerId}/outstanding")
    public ResponseEntity<BigDecimal> getOutstandingBalance(
            @PathVariable Long customerId
    ) {

        return ResponseEntity.ok(
                customerLedgerService.getOutstandingBalance(
                        currentBusiness.getBusinessId(),
                        customerId
                )
        );
    }
}