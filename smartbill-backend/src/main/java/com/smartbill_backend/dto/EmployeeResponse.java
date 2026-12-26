
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Employee;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonInclude;

public class EmployeeResponse {

    // "salary" is null (and omitted from JSON) unless the viewer is the Owner.


    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Long id;
    private String name;
    private String email;
    private String phone;
    private String role;
    private BigDecimal salary;
    private LocalDate joiningDate;
    private LocalDateTime createdAt;

    public EmployeeResponse(Employee employee, boolean includeSalary) {
        this.id = employee.getId();
        this.name = employee.getName();
        this.email = employee.getEmail();
        this.phone = employee.getPhone();
        this.role = employee.getRole();
        this.salary = includeSalary ? employee.getSalary() : null;
        this.joiningDate = employee.getJoiningDate();
        this.createdAt = employee.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getRole() {
        return role;
    }

    public BigDecimal getSalary() {
        return salary;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
