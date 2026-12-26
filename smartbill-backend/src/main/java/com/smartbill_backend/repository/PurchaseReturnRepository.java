package com.smartbill_backend.repository;

import com.smartbill_backend.entity.PurchaseReturn;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseReturnRepository
        extends JpaRepository<PurchaseReturn, Long> {

    List<PurchaseReturn> findByBusiness_IdOrderByReturnDateDesc(
            Long businessId
    );

    List<PurchaseReturn> findByPurchase_IdOrderByReturnDateDesc(
            Long purchaseId
    );
}