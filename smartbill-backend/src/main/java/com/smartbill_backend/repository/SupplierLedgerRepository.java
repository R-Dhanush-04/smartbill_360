
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.SupplierLedger;
import com.smartbill_backend.entity.SupplierLedgerType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupplierLedgerRepository
        extends JpaRepository<SupplierLedger, Long> {

    // Get supplier ledger history
    List<SupplierLedger> findByBusiness_IdAndSupplier_IdOrderByTransactionDateDescIdDesc(
            Long businessId,
            Long supplierId
    );

    // Get latest ledger balance
    Optional<SupplierLedger> findTopByBusiness_IdAndSupplier_IdOrderByIdDesc(
            Long businessId,
            Long supplierId
    );

    // Prevent duplicate ledger transactions
    boolean existsByBusiness_IdAndSupplier_IdAndTransactionTypeAndReferenceNumber(
            Long businessId,
            Long supplierId,
            SupplierLedgerType transactionType,
            String referenceNumber
    );

    // Check opening balance entry
    boolean existsByBusiness_IdAndSupplier_IdAndTransactionType(
            Long businessId,
            Long supplierId,
            SupplierLedgerType transactionType
    );
}
