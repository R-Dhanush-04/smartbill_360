
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Get all active categories for a business
    List<Category> findByBusiness_IdAndActiveTrue(Long businessId);

    // Get category by ID within the selected business
    Optional<Category> findByIdAndBusiness_IdAndActiveTrue(Long id, Long businessId);

    // Check duplicate active category name
    boolean existsByNameIgnoreCaseAndBusiness_IdAndActiveTrue(String name, Long businessId);

    // Check duplicate active category name excluding current category
    boolean existsByNameIgnoreCaseAndBusiness_IdAndIdNotAndActiveTrue(String name, Long businessId, Long id);
}
