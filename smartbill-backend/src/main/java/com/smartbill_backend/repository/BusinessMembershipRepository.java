
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.BusinessMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BusinessMembershipRepository
        extends JpaRepository<BusinessMembership, Long> {

    List<BusinessMembership> findByUser_IdAndActiveTrue(Long userId);


    List<BusinessMembership> findByBusiness_IdAndActiveTrue(Long businessId);

    Optional<BusinessMembership> findByUser_IdAndBusiness_IdAndActiveTrue(
            Long userId,
            Long businessId
    );

    boolean existsByUser_IdAndBusiness_IdAndActiveTrue(
            Long userId,
            Long businessId
    );
}
