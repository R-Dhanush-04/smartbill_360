
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.BillingCycle;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class SubscriptionPlanRequest {

    @NotBlank(message = "Plan name is required")
    @Size(max = 50)
    private String name;

    @NotBlank(message = "Plan code is required")
    @Size(max = 50)
    private String code;

    @Size(max = 500)
    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than zero")
    private BigDecimal price;

    @NotNull(message = "Duration is required")
    @Positive(message = "Duration must be positive")
    private Integer durationDays;

    @NotNull(message = "Maximum employees is required")
    @PositiveOrZero(message = "Maximum employees cannot be negative")
    private Integer maxEmployees;

    @NotNull(message = "Maximum products is required")
    @PositiveOrZero(message = "Maximum products cannot be negative")
    private Integer maxProducts;

    @NotNull(message = "Billing cycle is required")
    private BillingCycle billingCycle;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
    }

    public Integer getMaxEmployees() {
        return maxEmployees;
    }

    public void setMaxEmployees(Integer maxEmployees) {
        this.maxEmployees = maxEmployees;
    }

    public Integer getMaxProducts() {
        return maxProducts;
    }

    public void setMaxProducts(Integer maxProducts) {
        this.maxProducts = maxProducts;
    }

    public BillingCycle getBillingCycle() {
        return billingCycle;
    }

    public void setBillingCycle(BillingCycle billingCycle) {
        this.billingCycle = billingCycle;
    }
}
