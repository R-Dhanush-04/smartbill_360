
package com.smartbill_backend.service;

import com.smartbill_backend.dto.SupplierRequest;
import com.smartbill_backend.dto.SupplierResponse;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.Supplier;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.SupplierRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final BusinessRepository businessRepository;
    private final SupplierLedgerService supplierLedgerService;

    public SupplierService(
            SupplierRepository supplierRepository,
            BusinessRepository businessRepository,
            SupplierLedgerService supplierLedgerService
    ) {
        this.supplierRepository = supplierRepository;
        this.businessRepository = businessRepository;
        this.supplierLedgerService = supplierLedgerService;
    }

    // CREATE SUPPLIER
    @Transactional
    public SupplierResponse createSupplier(
            Long businessId,
            SupplierRequest request
    ) {
        validateBusinessId(businessId);
        validateRequest(request);

        Business business = businessRepository
                .findByIdAndActiveTrue(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Business not found or inactive"
                ));

        String name = request.getName().trim();

        validateDuplicateName(name, businessId, null);

        String email = clean(request.getEmail());
        String gstNumber = normalizeGst(request.getGstNumber());

        validateDuplicateEmail(email, businessId, null);
        validateDuplicateGst(gstNumber, businessId, null);

        BigDecimal openingBalance = request.getOpeningBalance() == null
                ? BigDecimal.ZERO
                : request.getOpeningBalance();

        Supplier supplier = new Supplier();

        supplier.setBusiness(business);
        supplier.setName(name);
        supplier.setPhone(clean(request.getPhone()));
        supplier.setEmail(email);
        supplier.setAddress(clean(request.getAddress()));
        supplier.setGstNumber(gstNumber);
        supplier.setOpeningBalance(openingBalance);
        supplier.setActive(true);

        Supplier savedSupplier = supplierRepository.save(supplier);

        // Record opening balance in supplier ledger
        supplierLedgerService.recordOpeningBalance(
                businessId,
                savedSupplier.getId()
        );

        return SupplierResponse.from(savedSupplier);
    }

    // GET ALL ACTIVE SUPPLIERS
    @Transactional(readOnly = true)
    public List<SupplierResponse> getSuppliers(Long businessId) {

        validateBusinessId(businessId);

        return supplierRepository
                .findByBusiness_IdAndActiveTrueOrderByNameAsc(businessId)
                .stream()
                .map(SupplierResponse::from)
                .toList();
    }

    // GET SUPPLIER BY ID
    @Transactional(readOnly = true)
    public SupplierResponse getSupplier(
            Long businessId,
            Long supplierId
    ) {
        return SupplierResponse.from(
                findActiveSupplier(businessId, supplierId)
        );
    }

    // UPDATE SUPPLIER
    @Transactional
    public SupplierResponse updateSupplier(
            Long businessId,
            Long supplierId,
            SupplierRequest request
    ) {
        validateRequest(request);

        Supplier supplier = findActiveSupplier(
                businessId,
                supplierId
        );

        String name = request.getName().trim();
        String email = clean(request.getEmail());
        String gstNumber = normalizeGst(request.getGstNumber());

        validateDuplicateName(name, businessId, supplierId);
        validateDuplicateEmail(email, businessId, supplierId);
        validateDuplicateGst(gstNumber, businessId, supplierId);

        supplier.setName(name);
        supplier.setPhone(clean(request.getPhone()));
        supplier.setEmail(email);
        supplier.setAddress(clean(request.getAddress()));
        supplier.setGstNumber(gstNumber);

        return SupplierResponse.from(
                supplierRepository.save(supplier)
        );
    }

    // SOFT DELETE SUPPLIER
    @Transactional
    public void deactivateSupplier(
            Long businessId,
            Long supplierId
    ) {
        Supplier supplier = findActiveSupplier(
                businessId,
                supplierId
        );

        supplier.setActive(false);
        supplierRepository.save(supplier);
    }

    // SEARCH SUPPLIERS
    @Transactional(readOnly = true)
    public List<SupplierResponse> searchSuppliers(
            Long businessId,
            String keyword
    ) {
        validateBusinessId(businessId);

        if (keyword == null || keyword.isBlank()) {
            return getSuppliers(businessId);
        }

        return supplierRepository
                .findByBusiness_IdAndActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(
                        businessId,
                        keyword.trim()
                )
                .stream()
                .map(SupplierResponse::from)
                .toList();
    }

    // DATABASE LEVEL PAGINATION
    @Transactional(readOnly = true)
    public Page<SupplierResponse> getSuppliersPage(
            Long businessId,
            String keyword,
            Pageable pageable
    ) {
        validateBusinessId(businessId);

        if (pageable == null || pageable.getPageSize() <= 0
                || pageable.getPageSize() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination details"
            );
        }

        Page<Supplier> supplierPage;

        if (keyword == null || keyword.isBlank()) {

            supplierPage = supplierRepository
                    .findByBusiness_IdAndActiveTrue(
                            businessId,
                            pageable
                    );

        } else {

            supplierPage = supplierRepository
                    .findByBusiness_IdAndActiveTrueAndNameContainingIgnoreCase(
                            businessId,
                            keyword.trim(),
                            pageable
                    );
        }

        return supplierPage.map(SupplierResponse::from);
    }

    // VALIDATE DUPLICATE SUPPLIER NAME
    private void validateDuplicateName(
            String name,
            Long businessId,
            Long currentSupplierId
    ) {
        boolean duplicate = supplierRepository
                .existsByNameIgnoreCaseAndBusiness_IdAndActiveTrue(
                        name,
                        businessId
                );

        if (duplicate) {
            if (currentSupplierId == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Supplier already exists"
                );
            }

            Supplier existing = supplierRepository
                    .findByIdAndBusiness_IdAndActiveTrue(
                            currentSupplierId,
                            businessId
                    )
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Supplier not found"
                    ));

            if (!existing.getName().equalsIgnoreCase(name)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another supplier already uses this name"
                );
            }
        }
    }

    // VALIDATE DUPLICATE EMAIL
    private void validateDuplicateEmail(
            String email,
            Long businessId,
            Long currentSupplierId
    ) {
        if (email == null) {
            return;
        }

        boolean duplicate = supplierRepository
                .existsByBusiness_IdAndEmailIgnoreCaseAndActiveTrue(
                        businessId,
                        email
                );

        if (duplicate) {
            if (currentSupplierId == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Supplier email already exists"
                );
            }

            Supplier existing = supplierRepository
                    .findByIdAndBusiness_IdAndActiveTrue(
                            currentSupplierId,
                            businessId
                    )
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Supplier not found"
                    ));

            if (existing.getEmail() == null
                    || !existing.getEmail().equalsIgnoreCase(email)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another supplier already uses this email"
                );
            }
        }
    }

    // VALIDATE DUPLICATE GST NUMBER
    private void validateDuplicateGst(
            String gstNumber,
            Long businessId,
            Long currentSupplierId
    ) {
        if (gstNumber == null) {
            return;
        }

        boolean duplicate = supplierRepository
                .existsByBusiness_IdAndGstNumberIgnoreCaseAndActiveTrue(
                        businessId,
                        gstNumber
                );

        if (duplicate) {
            if (currentSupplierId == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Supplier GST number already exists"
                );
            }

            Supplier existing = supplierRepository
                    .findByIdAndBusiness_IdAndActiveTrue(
                            currentSupplierId,
                            businessId
                    )
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Supplier not found"
                    ));

            if (existing.getGstNumber() == null
                    || !existing.getGstNumber().equalsIgnoreCase(gstNumber)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another supplier already uses this GST number"
                );
            }
        }
    }

    // FIND ACTIVE SUPPLIER WITH TENANT ISOLATION
    private Supplier findActiveSupplier(
            Long businessId,
            Long supplierId
    ) {
        validateBusinessId(businessId);

        if (supplierId == null || supplierId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid supplier ID"
            );
        }

        return supplierRepository
                .findByIdAndBusiness_IdAndActiveTrue(
                        supplierId,
                        businessId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Supplier not found"
                ));
    }

    // VALIDATE BUSINESS
    private void validateBusinessId(Long businessId) {

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Valid business login is required"
            );
        }
    }

    // VALIDATE REQUEST
    private void validateRequest(SupplierRequest request) {

        if (request == null
                || request.getName() == null
                || request.getName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Supplier name is required"
            );
        }

        if (request.getOpeningBalance() != null
                && request.getOpeningBalance()
                .compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Opening balance cannot be negative"
            );
        }
    }

    // NORMALIZE GST NUMBER
    private String normalizeGst(String gstNumber) {
        String value = clean(gstNumber);
        return value == null ? null : value.toUpperCase();
    }

    // CLEAN OPTIONAL STRINGS
    private String clean(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
