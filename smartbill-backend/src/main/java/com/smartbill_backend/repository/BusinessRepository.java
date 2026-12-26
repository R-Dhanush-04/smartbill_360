
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Business;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BusinessRepository extends JpaRepository<Business, Long> {

    List<Business> findByActiveTrue();

    Optional<Business> findByIdAndActiveTrue(Long id);

    long countByActiveTrue();

    long countByActiveFalse();

    Page<Business> findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String name,
            String email,
            Pageable pageable
    );
}
