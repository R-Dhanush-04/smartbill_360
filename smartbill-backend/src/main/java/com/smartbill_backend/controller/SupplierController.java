package com.smartbill_backend.controller;

import com.smartbill_backend.dto.SupplierRequest;
import com.smartbill_backend.dto.SupplierResponse;
import com.smartbill_backend.service.SupplierService;
import com.smartbill_backend.security.CurrentBusiness;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService supplierService;
    private final CurrentBusiness currentBusiness;

    public SupplierController(
            SupplierService supplierService,
            CurrentBusiness currentBusiness
    ) {
        this.supplierService = supplierService;
        this.currentBusiness = currentBusiness;
    }

    @PostMapping
    public ResponseEntity<SupplierResponse> createSupplier(
            @Valid @RequestBody SupplierRequest request
    ) {
        SupplierResponse response = supplierService.createSupplier(
                currentBusiness.getBusinessId(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<SupplierResponse>> getSuppliers(
            @RequestParam(required = false) String search
    ) {
        Long businessId = currentBusiness.getBusinessId();

        List<SupplierResponse> response =
                (search == null || search.isBlank())
                        ? supplierService.getSuppliers(businessId)
                        : supplierService.searchSuppliers(businessId, search);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{supplierId}")
    public ResponseEntity<SupplierResponse> getSupplier(
            @PathVariable Long supplierId
    ) {
        return ResponseEntity.ok(
                supplierService.getSupplier(
                        currentBusiness.getBusinessId(),
                        supplierId
                )
        );
    }

    @PutMapping("/{supplierId}")
    public ResponseEntity<SupplierResponse> updateSupplier(
            @PathVariable Long supplierId,
            @Valid @RequestBody SupplierRequest request
    ) {
        return ResponseEntity.ok(
                supplierService.updateSupplier(
                        currentBusiness.getBusinessId(),
                        supplierId,
                        request
                )
        );
    }

    @DeleteMapping("/{supplierId}")
    public ResponseEntity<Void> deactivateSupplier(
            @PathVariable Long supplierId
    ) {
        supplierService.deactivateSupplier(
                currentBusiness.getBusinessId(),
                supplierId
        );

        return ResponseEntity.noContent().build();
    }
    @GetMapping("/page")
    public ResponseEntity<Page<SupplierResponse>> getSuppliersPage(
            @RequestParam(required = false) String search,
            @PageableDefault(
                    size = 20,
                    sort = "name",
                    direction = Sort.Direction.ASC
            ) Pageable pageable
    ) {
        return ResponseEntity.ok(
                supplierService.getSuppliersPage(
                        currentBusiness.getBusinessId(),
                        search,
                        pageable
                )
        );
    }
}