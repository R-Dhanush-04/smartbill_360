
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    // Get all active employees for a business
    List<Employee> findByBusinessIdAndActiveTrue(Long businessId);

    // Get employee by ID within the selected business
    Optional<Employee> findByIdAndBusinessIdAndActiveTrue(Long id, Long businessId);

    // Check email existence within a business (including inactive records)
    boolean existsByEmailAndBusinessId(String email, Long businessId);

    // Check email existence excluding current employee
    boolean existsByEmailAndBusinessIdAndIdNot(String email, Long businessId, Long id);

    // Count active employees for dashboard
    long countByBusinessIdAndActiveTrue(Long businessId);
}
