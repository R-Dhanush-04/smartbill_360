
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findByBusinessIdAndActiveTrue(Long businessId);

    Optional<Branch> findByIdAndBusinessIdAndActiveTrue(
            Long id,
            Long businessId
    );

    boolean existsByBranchCodeAndBusinessId(
            String branchCode,
            Long businessId
    );

    boolean existsByBranchCodeAndBusinessIdAndIdNot(
            String branchCode,
            Long businessId,
            Long id
    );

    long countByBusinessIdAndActiveTrue(Long businessId);

    long countByActiveTrue();

    long countByActiveFalse();
}
