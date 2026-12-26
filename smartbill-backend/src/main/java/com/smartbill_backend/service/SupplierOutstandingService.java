package com.smartbill_backend.service;

import com.smartbill_backend.dto.SupplierOutstandingResponse;
import com.smartbill_backend.entity.Purchase;
import com.smartbill_backend.entity.PurchaseReturn;
import com.smartbill_backend.entity.PurchaseStatus;
import com.smartbill_backend.entity.Supplier;
import com.smartbill_backend.repository.PurchaseRepository;
import com.smartbill_backend.repository.PurchaseReturnRepository;
import com.smartbill_backend.repository.SupplierRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SupplierOutstandingService {

    private final PurchaseRepository purchaseRepository;
    private final PurchaseReturnRepository returnRepository;
    private final SupplierRepository supplierRepository;
    private final CurrentBusiness currentBusiness;

    public SupplierOutstandingService(
            PurchaseRepository purchaseRepository,
            PurchaseReturnRepository returnRepository,
            SupplierRepository supplierRepository,
            CurrentBusiness currentBusiness
    ) {
        this.purchaseRepository = purchaseRepository;
        this.returnRepository = returnRepository;
        this.supplierRepository = supplierRepository;
        this.currentBusiness = currentBusiness;
    }

    @Transactional(readOnly = true)
    public List<SupplierOutstandingResponse> getSupplierOutstanding() {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Valid business login is required"
            );
        }

        Map<Long, BigDecimal> purchases = new LinkedHashMap<>();
        Map<Long, BigDecimal> paid = new LinkedHashMap<>();
        Map<Long, BigDecimal> returns = new LinkedHashMap<>();
        Map<Long, Supplier> suppliers = new LinkedHashMap<>();

        // Include inactive suppliers to preserve their outstanding balances
        for (Supplier supplier :
                supplierRepository.findByBusiness_IdOrderByNameAsc(businessId)) {

            suppliers.put(supplier.getId(), supplier);
        }

        // Calculate received purchase totals and payments
        for (Purchase purchase :
                purchaseRepository.findByBusiness_IdOrderByPurchaseDateDesc(businessId)) {

            if (purchase.getStatus() != PurchaseStatus.RECEIVED) {
                continue;
            }

            Long supplierId = purchase.getSupplier().getId();

            purchases.merge(
                    supplierId,
                    zero(purchase.getTotalAmount()),
                    BigDecimal::add
            );

            paid.merge(
                    supplierId,
                    zero(purchase.getPaidAmount()),
                    BigDecimal::add
            );
        }

        // Include only completed purchase returns
        for (PurchaseReturn purchaseReturn :
                returnRepository.findByBusiness_IdOrderByReturnDateDesc(businessId)) {

            if (!"COMPLETED".equalsIgnoreCase(purchaseReturn.getStatus())) {
                continue;
            }

            Long supplierId = purchaseReturn.getPurchase()
                    .getSupplier()
                    .getId();

            returns.merge(
                    supplierId,
                    zero(purchaseReturn.getTotalAmount()),
                    BigDecimal::add
            );
        }

        // Calculate supplier outstanding balances
        return suppliers.values()
                .stream()
                .map(supplier -> {

                    Long supplierId = supplier.getId();

                    BigDecimal openingBalance =
                            zero(supplier.getOpeningBalance());

                    BigDecimal totalPurchases =
                            zero(purchases.get(supplierId));

                    BigDecimal totalPaid =
                            zero(paid.get(supplierId));

                    BigDecimal totalReturns =
                            zero(returns.get(supplierId));

                    BigDecimal outstanding = openingBalance
                            .add(totalPurchases)
                            .subtract(totalPaid)
                            .subtract(totalReturns);

                    return new SupplierOutstandingResponse(
                            supplierId,
                            supplier.getName(),
                            openingBalance,
                            totalPurchases,
                            totalPaid,
                            totalReturns,
                            outstanding
                    );
                })
                .toList();
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}