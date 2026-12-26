
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.PurchasePayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchasePaymentRepository
        extends JpaRepository<PurchasePayment, Long> {

    // Get payment history with latest payment first
    List<PurchasePayment>
    findByPurchase_IdOrderByPaymentDateDescIdDesc(Long purchaseId);

    // Check duplicate payment reference number
    boolean existsByPurchase_IdAndReferenceNumber(
            Long purchaseId,
            String referenceNumber
    );
}
