package com.smartbill_backend.repository;

import com.smartbill_backend.entity.CustomerLedger;
import com.smartbill_backend.entity.CustomerLedgerType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerLedgerRepository
        extends JpaRepository<CustomerLedger, Long> {

    boolean existsByBusiness_IdAndCustomer_IdAndTransactionTypeAndReferenceNumber(
            Long businessId,
            Long customerId,
            CustomerLedgerType transactionType,
            String referenceNumber
    );

    List<CustomerLedger>
    findByBusiness_IdAndCustomer_IdOrderByTransactionDateDescIdDesc(
            Long businessId,
            Long customerId
    );

    Optional<CustomerLedger>
    findTopByBusiness_IdAndCustomer_IdOrderByIdDesc(
            Long businessId,
            Long customerId
    );
}