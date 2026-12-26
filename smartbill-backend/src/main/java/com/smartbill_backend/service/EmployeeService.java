
package com.smartbill_backend.service;

import com.smartbill_backend.dto.EmployeeRequest;
import com.smartbill_backend.dto.EmployeeResponse;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.BusinessRole;
import com.smartbill_backend.entity.Employee;
import com.smartbill_backend.exception.ResourceNotFoundException;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.EmployeeRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final BusinessRepository businessRepository;
    private final CurrentBusiness currentBusiness;
    private final SubscriptionUsageLimitService usageLimitService;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            BusinessRepository businessRepository,
            CurrentBusiness currentBusiness,
            SubscriptionUsageLimitService usageLimitService) {

        this.employeeRepository = employeeRepository;
        this.businessRepository = businessRepository;
        this.currentBusiness = currentBusiness;
        this.usageLimitService = usageLimitService;
    }

    // Get all active employees of selected business.
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAllEmployees() {

        Long businessId = currentBusiness.getBusinessId();
        boolean includeSalary = canSeeSalary();

        return employeeRepository
                .findByBusinessIdAndActiveTrue(businessId)
                .stream()
                .map(employee -> new EmployeeResponse(employee, includeSalary))
                .toList();
    }

    // Get employee by ID.
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {

        return new EmployeeResponse(
                getActiveEmployee(id),
                canSeeSalary()
        );
    }

    // Create employee with subscription plan limit validation.
    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {

        validateRequest(request);

        Long businessId = currentBusiness.getBusinessId();

        Business business = businessRepository
                .findByIdAndActiveTrue(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Business not found or inactive"
                ));

        // Validate subscription and employee limit.
        usageLimitService.validateEmployeeLimit(businessId);

        String email = normalizeEmail(request.getEmail());

        if (employeeRepository.existsByEmailAndBusinessId(email, businessId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Employee email already exists"
            );
        }

        Employee employee = new Employee();

        copyRequestToEmployee(request, employee);
        employee.setBusiness(business);
        employee.setActive(true);

        Employee saved = employeeRepository.save(employee);

        return new EmployeeResponse(saved, canSeeSalary());
    }

    // Update employee.
    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {

        validateRequest(request);

        Long businessId = currentBusiness.getBusinessId();

        Employee employee = getActiveEmployee(id);

        String email = normalizeEmail(request.getEmail());

        if (employeeRepository.existsByEmailAndBusinessIdAndIdNot(
                email, businessId, id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Employee email already exists"
            );
        }

        copyRequestToEmployee(request, employee);

        Employee updated = employeeRepository.save(employee);

        return new EmployeeResponse(updated, canSeeSalary());
    }

    // Soft delete employee.
    @Transactional
    public void deleteEmployee(Long id) {

        Employee employee = getActiveEmployee(id);

        employee.setActive(false);

        employeeRepository.save(employee);
    }

    // Find active employee within selected business.
    private Employee getActiveEmployee(Long id) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid employee ID"
            );
        }

        Long businessId = currentBusiness.getBusinessId();

        return employeeRepository
                .findByIdAndBusinessIdAndActiveTrue(id, businessId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with id: " + id
                ));
    }

    // Only OWNER can see employee salaries.
    private boolean canSeeSalary() {

        return BusinessRole.OWNER.name()
                .equals(currentBusiness.getRole());
    }

    // Validate request.
    private void validateRequest(EmployeeRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Employee request is required"
            );
        }

        if (request.getName() == null || request.getName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Employee name is required"
            );
        }

        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Employee email is required"
            );
        }

        if (request.getRole() == null || request.getRole().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Employee role is required"
            );
        }

        if (request.getSalary() != null
                && request.getSalary().compareTo(BigDecimal.ZERO) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Salary cannot be negative"
            );
        }
    }

    // Normalize email.
    private String normalizeEmail(String email) {

        if (email == null) {
            return "";
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    // Copy request values to entity.
    private void copyRequestToEmployee(
            EmployeeRequest request,
            Employee employee) {

        employee.setName(request.getName().trim());
        employee.setEmail(normalizeEmail(request.getEmail()));

        employee.setPhone(
                request.getPhone() == null
                        ? null
                        : request.getPhone().trim()
        );

        employee.setRole(request.getRole().trim());
        employee.setSalary(request.getSalary());
        employee.setJoiningDate(request.getJoiningDate());
    }
}
