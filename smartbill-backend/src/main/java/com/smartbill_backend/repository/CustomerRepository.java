
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    // Get all active customers for a business
    List<Customer> findByBusinessIdAndActiveTrue(Long businessId);

    // Get customer by ID within the selected business
    Optional<Customer> findByIdAndBusinessIdAndActiveTrue(Long id, Long businessId);


    // Check duplicate active customer email
    boolean existsByEmailIgnoreCaseAndBusinessIdAndActiveTrue(
            String email,
            Long businessId
    );

    // Check duplicate email excluding current customer
    boolean existsByEmailIgnoreCaseAndBusinessIdAndIdNotAndActiveTrue(
            String email,
            Long businessId,
            Long id
    );

    // Check duplicate active customer phone number
    boolean existsByPhoneAndBusinessIdAndActiveTrue(String phone, Long businessId);

    // Check duplicate phone number excluding current customer
    boolean existsByPhoneAndBusinessIdAndIdNotAndActiveTrue(String phone, Long businessId, Long id);

    // Count active customers for dashboard
    long countByBusinessIdAndActiveTrue(Long businessId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT c
        FROM Customer c
        WHERE c.id = :customerId
          AND c.business.id = :businessId
          AND c.active = true
        """)
    Optional<Customer> findByIdAndBusinessIdAndActiveTrueForUpdate(
            @Param("customerId") Long customerId,
            @Param("businessId") Long businessId
    );

    boolean existsByIdAndBusinessIdAndActiveTrue(
            Long customerId,
            Long businessId
    );


}
