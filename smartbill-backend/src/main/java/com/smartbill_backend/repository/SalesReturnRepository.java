package com.smartbill_backend.repository;

import com.smartbill_backend.entity.SalesReturn;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface SalesReturnRepository
        extends JpaRepository<SalesReturn, Long> {

    List<SalesReturn> findByBusiness_IdOrderByCreatedAtDesc(
            Long businessId
    );

    List<SalesReturn> findByBusiness_IdAndInvoice_IdOrderByCreatedAtDesc(
            Long businessId,
            Long invoiceId
    );

    Optional<SalesReturn> findByIdAndBusiness_Id(
            Long id,
            Long businessId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT sr
        FROM SalesReturn sr
        WHERE sr.id = :returnId
          AND sr.business.id = :businessId
        """)
    Optional<SalesReturn> findByIdAndBusinessIdForUpdate(
            @Param("returnId") Long returnId,
            @Param("businessId") Long businessId
    );

}